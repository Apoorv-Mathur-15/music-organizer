package com.apoorv.musicorganizer;

import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(MusicOrganizerProperties.class)
public class MusicOrganizerApplication implements CommandLineRunner {

    public static void main(String[] args) {
        SpringApplication.run(MusicOrganizerApplication.class, args);
    }

    @Override
    public void run(String... args) {
        System.out.println("Music Organizer application started!");
    }

}
