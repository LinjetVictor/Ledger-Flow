package com.fintech.ledgerflow.repository;

import com.example.app.entity.Posting;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface PostingRepository extends JpaRepository<Posting, UUID> {

}
