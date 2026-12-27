package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.validator;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.parser.YamlCampaignParserImpl;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CampaignValidatorTest {

    private static final Set<QuestId> QUESTS = Set.of(QuestId.of("first"), QuestId.of("second"));

    private final CampaignValidator validator = new CampaignValidator();

    @Nested
    class ValidCatalogue {

        @Test
        void hasNoErrors() {
            // Act
            List<String> errors = validate("""
                    id: story
                    quests: [first]
                    completion: {final-quest: first}
                    next-campaigns: [sequel]
                    """, """
                    id: sequel
                    requirements:
                      - {type: CAMPAIGN_COMPLETED, campaign: story}
                    quests: [second]
                    """);

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void mayOmitEverythingButTheId() {
            // Act & Assert
            assertThat(validate("id: story")).isEmpty();
        }
    }

    @Nested
    class Ids {

        @Test
        void mustBePresentAndUnique() {
            // Act
            List<String> errors = validate("name: Nameless", "id: story", "id: story");

            // Assert
            assertThat(errors).containsExactly(
                    "<unknown>: 'id' must not be blank",
                    "story: 'id' is used by more than one campaign");
        }
    }

    @Nested
    class Quests {

        @Test
        void mustExistAndNotBeBlank() {
            // Act & Assert
            assertThat(validate("id: story\nquests: [first, missing, ' ', null]")).containsExactly(
                    "story: 'quests[2]' does not exist: missing",
                    "story: 'quests[3]' must not be blank",
                    "story: 'quests[4]' must not be empty");
        }

        @Test
        void belongToOneCampaignOnce() {
            // Act & Assert
            assertThat(validate("id: story\nquests: [first, first]", "id: sequel\nquests: [first]")).containsExactly(
                    "story: 'quests[2]' is listed more than once: first",
                    "sequel: 'quests[1]' already belongs to campaign story: first");
        }
    }

    @Nested
    class Completion {

        @Test
        void needsAFinalQuestOfTheSameCampaign() {
            // Act
            List<String> errors = validate(
                    "id: story\nquests: [first]\ncompletion: {final-quest: second}",
                    "id: sequel\nquests: [second]\ncompletion: {}");

            // Assert
            assertThat(errors).containsExactly(
                    "story: 'completion.final-quest' must be one of the campaign's quests: second",
                    "sequel: 'completion.final-quest' must not be blank");
        }
    }

    @Nested
    class References {

        @Test
        void mustNameKnownTypesAndCampaigns() {
            // Act
            List<String> errors = validate("""
                    id: story
                    requirements:
                      - {type: REACH_LEVEL, campaign: missing}
                      - {}
                      -
                    next-campaigns: [unknown, ' ']
                    """);

            // Assert
            assertThat(errors).containsExactly(
                    "story: 'requirements[1].type' is unknown: REACH_LEVEL (valid: [CAMPAIGN_COMPLETED])",
                    "story: 'requirements[1].campaign' does not exist: missing",
                    "story: 'requirements[2].type' must not be blank",
                    "story: 'requirements[2].campaign' must not be blank",
                    "story: 'requirements[3]' must not be empty",
                    "story: 'next-campaigns[1]' does not exist: unknown",
                    "story: 'next-campaigns[2]' must not be blank");
        }

        @Test
        void mustNotRequireEachOther() {
            // Act
            List<String> errors = validate(requiring("a", "b"), requiring("b", "a"), requiring("self", "self"),
                    "id: free", requiring("after_free", "free"));

            // Assert
            assertThat(errors).containsExactly(
                    "a: 'requirements' can never be met because the required campaigns form a cycle",
                    "b: 'requirements' can never be met because the required campaigns form a cycle",
                    "self: 'requirements' can never be met because the required campaigns form a cycle");
        }

        @Test
        void allowsFollowUpsThatPointBack() {
            // Act & Assert
            assertThat(validate("id: a\nnext-campaigns: [b]", "id: b\nnext-campaigns: [a]")).isEmpty();
        }

        private static String requiring(String id, String required) {
            return "id: " + id + "\nrequirements: [{type: CAMPAIGN_COMPLETED, campaign: " + required + "}]";
        }
    }

    private List<String> validate(String... documents) {
        List<CampaignConfig> campaigns = Stream.of(documents)
                .map(yaml -> new YamlCampaignParserImpl()
                        .parse(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))))
                .toList();
        return validator.validateAll(campaigns, QUESTS).lines();
    }
}
