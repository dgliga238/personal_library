package com.pls.service.search;

import com.pls.dto.request.CopySearchCriteria;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CopyFiltersTest {

    private final CopyFilter titleOrAuthor = new TitleOrAuthorFilter();
    private final CopyFilter genre = new GenreFilter();
    private final CopyFilter lendable = new LendableFilter();

    @Test
    @DisplayName("no search words -> no filter is active")
    void nothingActiveWithoutSearch() {
        CopySearchCriteria empty = new CopySearchCriteria(null, "  ", null);

        assertFalse(titleOrAuthor.isActive(empty));
        assertFalse(genre.isActive(empty));
        assertFalse(lendable.isActive(empty));
    }

    @Test
    @DisplayName("each filter is active only when its own field is filled")
    void eachFilterReactsToItsOwnField() {
        assertTrue(titleOrAuthor.isActive(new CopySearchCriteria("dune", null, null)));
        assertTrue(genre.isActive(new CopySearchCriteria(null, "Science fiction", null)));
        assertTrue(lendable.isActive(new CopySearchCriteria(null, null, false)));

        assertFalse(genre.isActive(new CopySearchCriteria("dune", null, null)));
        assertFalse(lendable.isActive(new CopySearchCriteria("dune", "Science fiction", null)));
    }
}
