package com.lmdp.movieflix.data.model;

import java.time.LocalDate;

public record CleanUser(
        int userId,
        String fullName,
        String email,
        int age,
        String ageGroup,
        short ageGroupOrder,
        String country,
        String subscriptionPlan,
        LocalDate signupDate
) {
}
