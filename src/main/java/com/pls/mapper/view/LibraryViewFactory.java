package com.pls.mapper.view;

import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.User;
import com.pls.dto.response.CopyView;
import com.pls.dto.response.ProfileView;

/**
 * Abstract Factory pattern: creates one consistent family of views of a library.
 * Code that lists a library is written once against this interface; the caller decides which family is produced.
 */
public interface LibraryViewFactory {

    CopyView createCopyView(BookCopy copy);

    ProfileView createProfileView(User user);
}
