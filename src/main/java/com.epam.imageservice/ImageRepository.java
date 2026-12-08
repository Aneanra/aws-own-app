package com.epam.imageservice;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImageRepository extends JpaRepository<Image, String> {
	Optional<Image> findByName(String name);
}
