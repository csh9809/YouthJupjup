package com.youthjupjup.backend.policy.repository;

import com.youthjupjup.backend.policy.entity.YouthPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

public interface YouthPolicyRepository extends JpaRepository<YouthPolicy, String> {
}