# A locked-down image like Part 14's: distroless, so no shell, no tar and no jcmd.
FROM gcr.io/distroless/java21-debian12
COPY target/classes /app
ENTRYPOINT ["/usr/bin/java", "-cp", "/app", "properly.part14.OrdersApp"]
