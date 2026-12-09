package com.epam.imageservice;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@RestController
public class ImageController {
	
	private final ImageRepository repo;
	private final S3Client s3;
	private final String bucket;
	
	public ImageController(ImageRepository repo, S3Client s3, @Value("${app.s3.bucket}") String bucket) {
		this.repo = repo;
		this.s3 = s3;
		this.bucket = bucket;
	}
	
	@GetMapping("/health")
	public ResponseEntity<Void> health() {
		return ResponseEntity.ok().build();
	}
	
	/** All images, or a single image when ?name= is given. */
	@GetMapping("/v1/images")
	public Object list(@RequestParam(required = false) String name) {
		if (name == null) {
			return repo.findAll();
		}
		return findByNameOr404(name);
	}
	
	@GetMapping("/v1/images/download")
	public ResponseEntity<byte[]> download(@RequestParam String name) {
		Image image = findByNameOr404(name);
		byte[] bytes = s3.getObjectAsBytes(GetObjectRequest.builder()
				.bucket(bucket).key(key(image)).build()).asByteArray();
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_OCTET_STREAM)
				.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
						.filename(image.getName() + "." + image.getFileExtension()).build().toString())
				.body(bytes);
	}

	@PostMapping(value = "/v1/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public Image upload(@RequestParam String name, @RequestParam MultipartFile image) throws IOException {
		if (image.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "image file is empty");
		}

		// --- REPLACE THE CONFLICT CHECK WITH THIS UPSERT LOGIC ---
		Image meta = repo.findByName(name).orElse(new Image());
		boolean isNew = (meta.getId() == null);

		if (isNew) {
			meta.setId(UUID.randomUUID().toString());
			meta.setName(name);
		}

		meta.setSize(image.getSize());
		meta.setFileExtension(extension(image.getOriginalFilename()));
		
		s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key(meta))
						.contentType(image.getContentType()).build(),
				RequestBody.fromBytes(image.getBytes()));
		return repo.save(meta);
	}
	
	@DeleteMapping("/v1/images/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable String id) {
		Image image = repo.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "image not found"));
		s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key(image)).build());
		repo.delete(image);
	}
	
	private Image findByNameOr404(String name) {
		return repo.findByName(name)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "image not found"));
	}
	
	private static String key(Image image) {
		return image.getName() + "." + image.getFileExtension();
	}
	
	private static String extension(String filename) {
		if (filename == null || !filename.contains(".")) {
			return "";
		}
		return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
	}
}
