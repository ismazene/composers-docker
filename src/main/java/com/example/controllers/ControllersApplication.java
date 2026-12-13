package com.example.controllers;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.EnableAsync;

import com.example.controllers.repository.ComposerRepository;
import com.example.controllers.repository.CsvBackedRepository;
import com.example.controllers.repository.MusicalPieceRepository;
import com.example.controllers.repository.SubscriberRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@SpringBootApplication
@EnableAsync
public class ControllersApplication {

	public static void main(String[] args) {
		SpringApplication.run(ControllersApplication.class, args);
	}

	@Bean
	CommandLineRunner initData(ComposerRepository composers, MusicalPieceRepository pieces, SubscriberRepository subscribers) {
		return args -> {
			for (CsvBackedRepository<?, ?> repo : new CsvBackedRepository<?, ?>[] { composers, pieces, subscribers }) {
				copyInitialCsv(repo.getFile());
				log.info("Cargados {} elementos de {}", repo.loadFromCsv(), repo.getFile().getFileName());
			}
		};
	}

	private static void copyInitialCsv(Path file) throws IOException {
		ClassPathResource initial = new ClassPathResource("data/" + file.getFileName());
		if (Files.exists(file) || !initial.exists()) return;
		Files.createDirectories(file.toAbsolutePath().getParent());
		try (InputStream in = initial.getInputStream()) {
			Files.copy(in, file);
		}
		log.info("Creado {} con los datos iniciales", file);
	}
}
