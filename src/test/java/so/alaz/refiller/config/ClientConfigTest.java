package so.alaz.refiller.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class ClientConfigTest {

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @Test
    void aLegacyFileMigratesWithoutBroadeningDeposits() {
        ClientConfig.Parsed parsed = ClientConfig.fromJson(json("""
            {"enabled": true, "range": 10, "rangeY": 2, "ignoreHotbar": false, "allowEmptyDeposit": true,
             "playSound": false, "showToast": true, "sortMode": "CATEGORY", "requireModifierToScroll": false,
             "enableDoubleClickSort": false, "sortHighlightedItem": false, "fallbackOpenContainerOnly": true}
            """));

        ClientConfig c = parsed.config();
        assertThat(parsed.legacy()).isTrue();
        assertThat(c.range).isEqualTo(10);
        assertThat(c.rangeY).isEqualTo(2);
        assertThat(c.ignoreHotbar).isFalse();
        assertThat(c.depositPolicy).isEqualTo(DepositPolicy.MATCHING_OR_EMPTY_CONTAINER);
        assertThat(c.playSound).isFalse();
        assertThat(c.sortMode).isEqualTo(SortMode.CATEGORY);
        assertThat(c.enableDoubleClickSort).isFalse();
        assertThat(c.enableMiddleClickSort).isTrue();
        assertThat(c.sortScope).isEqualTo(SortScope.BOTH);
    }

    @Test
    void aLegacyFileWithoutEmptyDepositStaysMatchingOnly() {
        ClientConfig c = ClientConfig.fromJson(json("{\"allowEmptyDeposit\": false}")).config();

        assertThat(c.depositPolicy).isEqualTo(DepositPolicy.MATCHING_ONLY);
        assertThat(c.sortScope).isEqualTo(SortScope.HOVERED);
    }

    @Test
    void outOfRangeAndWrongTypesFallBackOrClamp() {
        ClientConfig.Parsed parsed = ClientConfig.fromJson(json("""
            {"schemaVersion": 2, "range": 500, "rangeY": -4, "enabled": "yes", "sortMode": "COLOR",
             "depositPolicy": null, "playSound": 1, "showButtons": false, "sortScope": "both"}
            """));

        ClientConfig c = parsed.config();
        assertThat(parsed.legacy()).isFalse();
        assertThat(c.range).isEqualTo(ClientConfig.MAX_RANGE);
        assertThat(c.rangeY).isEqualTo(ClientConfig.MIN_RANGE);
        assertThat(c.enabled).isTrue();
        assertThat(c.sortMode).isEqualTo(SortMode.NAME);
        assertThat(c.depositPolicy).isEqualTo(DepositPolicy.MATCHING_ONLY);
        assertThat(c.playSound).isTrue();
        assertThat(c.showButtons).isFalse();
        assertThat(c.sortScope).isEqualTo(SortScope.BOTH);
        assertThat(parsed.warnings()).hasSize(5);
    }

    @Test
    void aSavedConfigReadsBackUnchanged() {
        ClientConfig c = new ClientConfig();
        c.range = 12;
        c.depositPolicy = DepositPolicy.MATCHING_OR_EMPTY_CONTAINER;
        c.sortScope = SortScope.BOTH;

        ClientConfig.Parsed parsed = ClientConfig.fromJson(c.toJson().getAsJsonObject());

        assertThat(parsed.warnings()).isEmpty();
        assertThat(parsed.legacy()).isFalse();
        assertThat(parsed.config().toJson()).isEqualTo(c.toJson());
    }

    @Test
    void loadingALegacyFileBacksItUpAndRewritesIt(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("refiller.json");
        String legacy = "{\"range\": 9, \"allowEmptyDeposit\": true}";
        Files.writeString(file, legacy, StandardCharsets.UTF_8);

        ClientConfig c = ClientConfigManager.load(file);

        assertThat(c.range).isEqualTo(9);
        assertThat(Files.readString(dir.resolve("refiller.json.v1.bak"))).isEqualTo(legacy);
        assertThat(json(Files.readString(file)).get("schemaVersion").getAsInt()).isEqualTo(ClientConfig.SCHEMA_VERSION);
        assertThat(json(Files.readString(file)).get("depositPolicy").getAsString()).isEqualTo("MATCHING_OR_EMPTY_CONTAINER");
    }

    @Test
    void anUnreadableFileIsKeptAsideAndLeftInPlace(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("refiller.json");
        Files.writeString(file, "{ \"range\": 9,, }", StandardCharsets.UTF_8);

        ClientConfig c = ClientConfigManager.load(file);

        assertThat(c.range).isEqualTo(new ClientConfig().range);
        assertThat(Files.readString(file)).isEqualTo("{ \"range\": 9,, }");
        assertThat(Files.exists(dir.resolve("refiller.json.invalid"))).isTrue();
    }

    @Test
    void aMissingFileIsCreatedWithDefaults(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("sub").resolve("refiller.json");

        ClientConfigManager.load(file);

        assertThat(ClientConfig.fromJson(json(Files.readString(file))).warnings()).isEmpty();
        try (var listing = Files.list(file.getParent())) {
            assertThat(listing.map(p -> p.getFileName().toString())).containsExactly("refiller.json");
        }
    }

    @Test
    void serverPolicyIsClampedToItsHardLimits() {
        ServerPolicy p = ServerPolicy.fromJson(json("""
            {"maxHorizontalRange": 64, "maxVerticalRange": 0, "maxContainersPerOperation": 100000,
             "requestCooldownTicks": -1, "maxOperationsPerTick": 2.5}
            """)).policy();

        assertThat(p.maxHorizontalRange()).isEqualTo(ServerPolicy.HARD_MAX_RANGE);
        assertThat(p.maxVerticalRange()).isEqualTo(1);
        assertThat(p.maxContainersPerOperation()).isEqualTo(ServerPolicy.HARD_MAX_CONTAINERS);
        assertThat(p.requestCooldownTicks()).isZero();
        assertThat(p.maxOperationsPerTick()).isEqualTo(ServerPolicy.defaults().maxOperationsPerTick());
    }
}
