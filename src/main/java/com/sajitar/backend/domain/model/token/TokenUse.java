package com.sajitar.backend.domain.model.token;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum TokenUse {

    ACCESS("ACCESS"),
    REFRESH("REFRESH");

    private final String value;

}
