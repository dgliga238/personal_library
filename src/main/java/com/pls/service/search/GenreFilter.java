package com.pls.service.search;

import com.pls.domain.entity.BookCopy;
import com.pls.dto.request.CopySearchCriteria;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

// Exactly this genre, ignoring upper/lower case.
@Component
public class GenreFilter implements CopyFilter {

    @Override
    public boolean isActive(CopySearchCriteria criteria) {
        return criteria.genre() != null && !criteria.genre().isBlank();
    }

    @Override
    public Specification<BookCopy> toSpecification(CopySearchCriteria criteria) {
        String genre = criteria.genre().trim().toLowerCase();
        return (root, query, cb) -> cb.equal(cb.lower(root.get("book").get("genre")), genre);
    }
}
