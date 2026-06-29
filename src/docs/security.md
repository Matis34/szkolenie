# Security

The project uses **OAuth2 + JWT** resource server security with Keycloak for integration testing.

## Current Configuration

```java
@Bean
public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(auth -> auth
        .requestMatchers(
            PathPatternRequestMatcher.pathPattern("/protocols/**")).permitAll()
        .requestMatchers(
            PathPatternRequestMatcher.pathPattern("/actuator/health/**")).permitAll()
        .requestMatchers(
            PathPatternRequestMatcher.pathPattern("/actuator/info")).permitAll()
        .anyRequest().authenticated()
    ).oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
    return http.build();
}
```

## Public Endpoints

| Endpoint | Reason |
|---|---|
| `/protocols/**` | Devices authenticate differently (IoT protocols) |
| `/actuator/health/**` | Health checks (K8s liveness/readiness) |
| `/actuator/info` | Application metadata |

All other endpoints require JWT authentication.

## How to implement

- New endpoints default to `authenticated()` — no assumption of public access
- Explicitly permit public endpoints with specific path matchers
- Integration tests use `AuthFixture` with Keycloak testcontainer (OIDC password grant)
- Security scanning via SpotBugs with FindSecBugs plugin and Trivy vulnerability scanner

## Best practices

- Security is opt-out — all endpoints authenticated by default
- Protocol endpoints are the only exception for device-specific auth
- Security decisions are visible in `AppConfiguration.filterChain()`
- Integration tests exercise real JWT tokens through Keycloak

## What to avoid / NOGO

- No `permitAll()` without explicit justification
- No security assumptions inherited from dependencies — each endpoint needs explicit decision
- No disabling security in tests — use Keycloak testcontainer, not `@AutoConfigureMockMvc(addFilters = false)`
