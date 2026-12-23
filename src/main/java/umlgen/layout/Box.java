package umlgen.layout;

import lombok.*;

/** A box to be placed. Only its smallest size is known. */
public record Box(@NonNull String id, @NonNull Size size) {}
