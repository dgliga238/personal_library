package com.pls.dto.response;

// Abstract product of the Abstract Factory pattern: how one book copy is shown.

public interface CopyView {

    Long id();

    BookResponse book();
}
