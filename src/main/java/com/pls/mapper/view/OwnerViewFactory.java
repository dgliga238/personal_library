package com.pls.mapper.view;

import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.User;
import com.pls.dto.response.BookCopyResponse;
import com.pls.dto.response.UserProfileResponse;
import com.pls.mapper.BookMapper;
import org.springframework.stereotype.Component;

/**
 * Concrete factory for the owner family: the user's own copies and profile, including private data.
 * The return types are the concrete products, so services that always need the owner view get them directly.
 */
@Component
public class OwnerViewFactory implements LibraryViewFactory {

    @Override
    public BookCopyResponse createCopyView(BookCopy copy) {
        return new BookCopyResponse(
                copy.getId(),
                BookMapper.toResponse(copy.getBook()),
                copy.getCondition(),
                copy.getAcquisitionDate(),
                copy.getNote(),
                copy.isLendable(),
                copy.getCreatedAt());
    }

    @Override
    public UserProfileResponse createProfileView(User user) {
        return new UserProfileResponse(
                user.getUsername(),
                user.getEmail(),
                user.getDisplayName(),
                user.getBio(),
                user.getCreatedAt());
    }
}
