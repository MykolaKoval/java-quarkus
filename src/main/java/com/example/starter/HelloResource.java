package com.example.starter;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class HelloResource {

    public record Greeting(String message) {}

    @GET
    public Greeting hello() {
        return new Greeting("Hello from java-quarkus");
    }
}
