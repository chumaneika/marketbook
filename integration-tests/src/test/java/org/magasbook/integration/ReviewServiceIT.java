package org.magasbook.integration;

import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewServiceIT extends MarketITSupport {
    @Test
    void onlyVerifiedBuyersCanPostAndEachBuyerContributesOneRating() {
        var admin = admin();
        String book = createBook(admin, 5);
        var first = customer().api();
        var second = customer().api();
        String product = REVIEWS + "/products/" + book;
        String rating = product + "/rating";
        assertTrue(first.get(rating).get("averageRating").isNull());
        var review = review(book, 4);
        String order = checkout(first, book);
        assertFalse(first.get(product + "/purchased").asBoolean());
        first.post(REVIEWS + "/create", review, 403);

        fulfill(admin, order, book);
        awaitPurchase(first, book);
        var posted = first.post(REVIEWS + "/create", review, 200);
        first.post(REVIEWS + "/create", review, 409);
        second.post(REVIEWS + "/create", review, 403);
        fulfill(admin, checkout(second, book), book);
        awaitPurchase(second, book);
        second.post(REVIEWS + "/create", review(book, 5), 200);

        var summary = first.get(rating);
        assertEquals(2, summary.get("reviewCount").asInt());
        assertEquals(4.5, summary.get("averageRating").asDouble());
        assertEquals(posted, first.get(product + "?page=1&size=1").get("content").get(0));
        assertEquals(1, first.get(REVIEWS + "/me").get("content").size());
    }

    @Test
    void authorControlsEditsAndDeletionWhileOtherUsersCanUpdateTheirReports() {
        var admin = admin();
        String book = createBook(admin, 3);
        var author = customer().api();
        var reporter = customer();
        fulfill(admin, checkout(author, book), book);
        awaitPurchase(author, book);
        String id = author.post(REVIEWS + "/create", review(book, 4), 200).get("id").asString();
        String path = REVIEWS + "/" + id;
        var edit = Map.of("id", id, "title", "Updated review", "description", "Updated description", "rating", 3);
        reporter.api().put(REVIEWS + "/update-review", edit, 403);
        reporter.api().delete(path, 403);
        author.put(REVIEWS + "/update-review", edit, 204);
        assertEquals(3, author.get(path).get("rating").asInt());

        author.put(path + "/report", Map.of("reason", "Spam"), 403);
        reporter.api().put(path + "/report", Map.of("reason", "Spam"), 204);
        reporter.api().put(path + "/report", Map.of("reason", "Duplicate content"), 204);
        var reviews = market.database("review_db");
        String reports = "SELECT reason FROM review_reports WHERE reporter_uuid = ?";
        assertEquals("Duplicate content", reviews.queryForObject(reports, String.class, reporter.id()));

        author.delete(path, 204);
        author.request("GET", path, null, 404);
        assertTrue(reviews.queryForList(reports, reporter.id()).isEmpty());
        assertEquals(0, author.get(REVIEWS + "/products/" + book + "/rating").get("reviewCount").asInt());
    }

    private void awaitPurchase(Api buyer, String book) {
        eventually("order.completed recorded by review-service").until(() ->
                buyer.get(REVIEWS + "/products/" + book + "/purchased").asBoolean());
    }

    private Map<String, Object> review(String book, int rating) {
        return Map.of("productId", book, "rating", rating,
                "title", "Great book", "description", "Well written with engaging characters");
    }
}
