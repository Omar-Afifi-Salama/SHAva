package com.demo.models;

/**
 * Aggregated like/dislike counts for one post.
 * Hydrated from raw SQL with a RowMapper lambda — the escape hatch below the ORM.
 */
public record VoteTally(int postId, int likes, int dislikes) {}
