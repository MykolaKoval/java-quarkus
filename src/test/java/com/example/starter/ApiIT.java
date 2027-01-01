package com.example.starter;

import io.quarkus.test.junit.QuarkusIntegrationTest;

/** Ті самі перевірки, але проти зібраного артефакту в окремому процесі. */
@QuarkusIntegrationTest
class ApiIT extends ApiTest {}
