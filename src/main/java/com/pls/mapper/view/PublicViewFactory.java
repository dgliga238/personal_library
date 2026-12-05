package com.pls.mapper.view;

import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.User;
import com.pls.dto.response.PublicCopyResponse;
import com.pls.dto.response.PublicProfileResponse;
import com.pls.mapper.BookMapper;
import com.pls.repository.BookCopyRepository;
import org.springframework.stereotype.Component;

/**
 * Concrete factory for the public family: what other users may see.
 * Private data (email, copy note, acquisition date) is never copied into these views.
 */
@Component
public class PublicViewFactory implements LibraryViewFactory {

    private final BookCopyRepository bookCopyRepository;

    public PublicViewFactory(BookCopyRepository bookCopyRepository) {
        this.bookCopyRepository = bookCopyRepository;
    }

    @Override
    public PublicCopyResponse createCopyView(BookCopy copy) {
        return new PublicCopyResponse(
                copy.getId(),
                BookMapper.toResponse(copy.getBook()),
                copy.getCondition(),
                copy.availability());
    }

    @Override
    public PublicProfileResponse createProfileView(User user) {
        return new PublicProfileResponse(
                user.getUsername(),
                user.getDisplayName(),
                user.getBio(),
                user.getCreatedAt(),
                bookCopyRepository.countByOwnerId(user.getId()));
    }
}
