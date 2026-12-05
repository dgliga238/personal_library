package com.pls.service;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.User;
import com.pls.dto.request.CopySearchCriteria;
import com.pls.dto.request.CreateCopyRequest;
import com.pls.dto.request.UpdateCopyRequest;
import com.pls.dto.response.BookCopyResponse;
import com.pls.dto.response.CopyView;
import com.pls.dto.response.PageResponse;
import com.pls.exception.ResourceNotFoundException;
import com.pls.mapper.view.LibraryViewFactory;
import com.pls.mapper.view.OwnerViewFactory;
import com.pls.exception.BusinessRuleException;
import com.pls.repository.BookCopyRepository;
import com.pls.repository.LoanRepository;
import com.pls.repository.UserRepository;
import com.pls.service.search.CopyFilter;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BookCopyService {

    private final BookCopyRepository bookCopyRepository;
    private final UserRepository userRepository;
    private final BookService bookService;
    private final OwnerViewFactory ownerViewFactory;
    private final List<CopyFilter> filters;
    private final LoanRepository loanRepository;

    // Spring finds every class that implements CopyFilter and passes them all in this list (Strategy pattern).
    public BookCopyService(BookCopyRepository bookCopyRepository, UserRepository userRepository,
                           BookService bookService, OwnerViewFactory ownerViewFactory, List<CopyFilter> filters,
                           LoanRepository loanRepository) {
        this.bookCopyRepository = bookCopyRepository;
        this.userRepository = userRepository;
        this.bookService = bookService;
        this.ownerViewFactory = ownerViewFactory;
        this.filters = filters;
        this.loanRepository = loanRepository;
    }

    @Transactional
    public BookCopyResponse addCopy(Long ownerId, CreateCopyRequest request) {
        Book book = bookService.findOrCreate(request);
        // getReferenceById does not query the database: the owner is only needed for its id (owner_id).
        User owner = userRepository.getReferenceById(ownerId);
        BookCopy copy = new BookCopy(book, owner, request.condition());
        copy.setAcquisitionDate(request.acquisitionDate());
        copy.setNote(blankToNull(request.note()));
        copy.setLendable(request.lendable() == null || request.lendable());
        return ownerViewFactory.createCopyView(bookCopyRepository.save(copy));
    }

    @Transactional(readOnly = true)
    public PageResponse<CopyView> listMyCopies(Long ownerId, CopySearchCriteria criteria,
                                               int page, int size, String sort, String direction) {
        return listCopies(ownerId, criteria, page, size, sort, direction, ownerViewFactory);
    }

    /**
     * Lists a library with the given view family (Abstract Factory). The owner's list uses the owner factory;
     * browsing another user's library will call this with the public factory.
     */
    @Transactional(readOnly = true)
    public PageResponse<CopyView> listCopies(Long ownerId, CopySearchCriteria criteria,
                                             int page, int size, String sort, String direction,
                                             LibraryViewFactory viewFactory) {
        PageRequest pageRequest = PageRequest.of(page, size, toSort(sort, direction));
        return PageResponse.of(bookCopyRepository.findAll(buildSearch(ownerId, criteria), pageRequest),
                viewFactory::createCopyView);
    }

    // Always "copies of this owner", plus one condition for every filter the user asked for.
    // This method does not know which filters exist: adding a filter means adding one class.
    private Specification<BookCopy> buildSearch(Long ownerId, CopySearchCriteria criteria) {
        Specification<BookCopy> search = (root, query, cb) -> cb.equal(root.get("owner").get("id"), ownerId);
        for (CopyFilter filter : filters) {
            if (filter.isActive(criteria)) {
                search = search.and(filter.toSpecification(criteria));
            }
        }
        return search;
    }

    @Transactional(readOnly = true)
    public BookCopyResponse getCopy(Long ownerId, Long copyId) {
        return ownerViewFactory.createCopyView(findOwnCopy(ownerId, copyId));
    }

    @Transactional
    public BookCopyResponse updateCopy(Long ownerId, Long copyId, UpdateCopyRequest request) {
        BookCopy copy = findOwnCopy(ownerId, copyId);
        copy.setCondition(request.condition());
        copy.setAcquisitionDate(request.acquisitionDate());
        copy.setNote(blankToNull(request.note()));
        copy.setLendable(request.lendable());
        return ownerViewFactory.createCopyView(copy);
    }

    @Transactional
    public void deleteCopy(Long ownerId, Long copyId) {
        BookCopy copy = findOwnCopy(ownerId, copyId);
        if (loanRepository.existsByCopyIdAndReturnDateIsNull(copyId)) {
            throw new BusinessRuleException("A copy that is on loan cannot be deleted");
        }
        bookCopyRepository.delete(copy);
    }

    private BookCopy findOwnCopy(Long ownerId, Long copyId) {
        return bookCopyRepository.findByIdAndOwnerId(copyId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Book copy " + copyId + " not found"));
    }

    //  The id is a tie-breaker, so copies with the same title keep a stable order between pages.
    private static Sort toSort(String sort, String direction) {
        String property = switch (sort) {
            case "author" -> "book.authors";
            case "dateAdded" -> "createdAt";
            default -> "book.title";
        };
        Sort.Direction sortDirection = "desc".equals(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(sortDirection, property).and(Sort.by("id"));
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
