package com.youthjupjup.backend.policy.repository;

import com.youthjupjup.backend.policy.entity.YouthPolicyRaw;
import org.springframework.data.jpa.repository.JpaRepository;

public interface YouthPolicyRawRepository extends JpaRepository<YouthPolicyRaw, String> {
}