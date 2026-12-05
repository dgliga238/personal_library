package com.pls.dto.request;

/**
 * What the user searches for in a library. Filled from the URL, e.g. ?q=dune&genre=Science fiction&lendable=true.
 * Every field is optional: a missing field means "don't filter by this".
 */
public record CopySearchCriteria(
        String q,
        String genre,
        Boolean lendable
) {
}
