package io.github.bharathgopalswamy.accessgate.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Base for tests that run the whole app against a real PostgreSQL database with the demo data loaded
 * (in CI a PostgreSQL service container; locally {@code docker compose up -d db}).
 * Each test runs in a transaction that is rolled back, so tests don't affect each other.
 */
@SpringBootTest(properties = "accessgate.expiry.cron=-")
@AutoConfigureMockMvc
@Transactional
abstract class IntegrationTest {

    static final String PASSWORD = "demo1234";

    // Demo entitlement ids (see V2__demo_data.sql)
    static final long CLAIMS_VIEW = 1;
    static final long CLAIMS_EDIT = 2;
    static final long CLAIMS_APPROVE = 3;
    static final long PAY_CREATE = 4;
    static final long PAY_APPROVE = 5;
    static final long HR_VIEW = 7;
    static final long REPORTS_VIEW = 9;
    static final long REPORTS_EXPORT = 10;

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    ResultActions getAs(String user, String url) throws Exception {
        return mvc.perform(get(url).with(httpBasic(user, PASSWORD)));
    }

    ResultActions postAs(String user, String url, Object body) throws Exception {
        var request = post(url).with(httpBasic(user, PASSWORD));
        if (body != null) {
            request = request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request);
    }

    JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }
}
