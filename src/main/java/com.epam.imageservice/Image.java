package com.epam.imageservice;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "images")
public class Image {
	
	@Id
	private String id;
	
	@Column(nullable = false, unique = true)
	private String name;
	
	@Column(nullable = false)
	private Long size;
	
	@Column(nullable = false)
	private String fileExtension;
	
	@Column(nullable = false)
	private Instant lastUpdated;
	
	@PrePersist
	@PreUpdate
	void touch() {
		lastUpdated = Instant.now();
	}
	
	public String getId() { return id; }
	public void setId(String id) { this.id = id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public Long getSize() { return size; }
	public void setSize(Long size) { this.size = size; }
	public String getFileExtension() { return fileExtension; }
	public void setFileExtension(String fileExtension) { this.fileExtension = fileExtension; }
	public Instant getLastUpdated() { return lastUpdated; }
	public void setLastUpdated(Instant lastUpdated) { this.lastUpdated = lastUpdated; }
}
