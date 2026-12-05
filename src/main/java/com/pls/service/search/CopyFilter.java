package com.pls.service.search;

import com.pls.domain.entity.BookCopy;
import com.pls.dto.request.CopySearchCriteria;
import org.springframework.data.jpa.domain.Specification;

/**
 * Strategy pattern: one search criterion. Each implementation knows when it applies
 * and how to turn itself into a database condition (a Specification = one piece of a WHERE clause).
 */
public interface CopyFilter {

    boolean isActive(CopySearchCriteria criteria);

    Specification<BookCopy> toSpecification(CopySearchCriteria criteria);
}
