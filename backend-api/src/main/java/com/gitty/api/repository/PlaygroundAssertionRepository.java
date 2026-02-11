package com.gitty.api.repository;

import com.gitty.api.entity.PlaygroundAssertion;
import com.gitty.api.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PlaygroundAssertionRepository extends JpaRepository<PlaygroundAssertion, UUID> {

    List<PlaygroundAssertion> findByCreatedByOrderByCreatedAtDesc(User user);

    List<PlaygroundAssertion> findAllByOrderByCreatedAtDesc();
}
