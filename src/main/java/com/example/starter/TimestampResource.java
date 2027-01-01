package com.example.starter;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.time.Instant;

@Path("/timestamp")
@Produces(MediaType.APPLICATION_JSON)
public class TimestampResource {

    public record Timestamp(Instant timestamp) {}

    @GET
    public Timestamp timestamp() {
        return new Timestamp(Instant.now());
    }
}
