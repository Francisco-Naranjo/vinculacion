package com.app.municipio.modules.users.repositories;

import com.app.municipio.modules.users.models.Certificates;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CertificatesRepository extends JpaRepository<Certificates, Long> {
}
