package com.pls.service.search;

import com.pls.domain.entity.BookCopy;
import com.pls.dto.request.CopySearchCriteria;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

// Only copies the owner is willing to lend (lendable=true), or only those they are not (lendable=false).
@Component
public class LendableFilter implements CopyFilter {

    @Override
    public boolean isActive(CopySearchCriteria criteria) {
        return criteria.lendable() != null;
    }

    @Override
    public Specification<BookCopy> toSpecification(CopySearchCriteria criteria) {
        boolean lendable = criteria.lendable();
        return (root, query, cb) -> cb.equal(root.get("lendable"), lendable);
    }
}
