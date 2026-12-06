package com.ytree.accountmanagement.model;

/** One invalid field in a request, listed in a 400 problem detail's {@code errors}. */
public record ValidationError(String field, String message) {}
