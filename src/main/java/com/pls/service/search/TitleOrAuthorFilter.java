package com.pls.service.search;

import com.pls.domain.entity.BookCopy;
import com.pls.dto.request.CopySearchCriteria;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

// Part of the title or of the authors, ignoring upper/lower case: "dune" finds "Dune" and "Dune Messiah".
@Component
public class TitleOrAuthorFilter implements CopyFilter {

    @Override
    public boolean isActive(CopySearchCriteria criteria) {
        return criteria.q() != null && !criteria.q().isBlank();
    }

    @Override
    public Specification<BookCopy> toSpecification(CopySearchCriteria criteria) {
        String pattern = "%" + criteria.q().trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("book").get("title")), pattern),
                cb.like(cb.lower(root.get("book").get("authors")), pattern));
    }
}
