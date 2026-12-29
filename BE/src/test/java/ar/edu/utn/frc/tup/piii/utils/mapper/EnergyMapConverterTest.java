package ar.edu.utn.frc.tup.piii.utils.mapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link EnergyMapConverter}.
 * No mocks needed — the converter uses a static ObjectMapper internally.
 */
class EnergyMapConverterTest {

    private EnergyMapConverter converter;

    @BeforeEach
    void setUp() {
        converter = new EnergyMapConverter();
    }

    // ======================================================================
    // convertToDatabaseColumn(Map<String, Integer>) → String
    // ======================================================================

    @Test
    void convertToDatabaseColumn_should_returnEmptyJson_when_mapIsNull() {
        String result = converter.convertToDatabaseColumn(null);

        assertEquals("{}", result);
    }

    @Test
    void convertToDatabaseColumn_should_returnEmptyJson_when_mapIsEmpty() {
        String result = converter.convertToDatabaseColumn(new HashMap<>());

        assertEquals("{}", result);
    }

    @Test
    void convertToDatabaseColumn_should_serializeMap_when_mapHasOneEntry() {
        Map<String, Integer> map = new HashMap<>();
        map.put("FIRE", 2);

        String result = converter.convertToDatabaseColumn(map);

        assertNotNull(result);
        assertTrue(result.contains("\"FIRE\""));
        assertTrue(result.contains("2"));
    }

    @Test
    void convertToDatabaseColumn_should_serializeAllEntries_when_mapHasMultipleEntries() {
        // Use LinkedHashMap to control insertion order for deterministic assertions
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("WATER", 1);
        map.put("COLORLESS", 2);

        String result = converter.convertToDatabaseColumn(map);

        assertNotNull(result);
        assertTrue(result.contains("\"WATER\""));
        assertTrue(result.contains("\"COLORLESS\""));
        assertTrue(result.contains("1"));
        assertTrue(result.contains("2"));
    }

    @Test
    void convertToDatabaseColumn_should_produceValidJson() {
        Map<String, Integer> map = new HashMap<>();
        map.put("PSYCHIC", 3);

        String result = converter.convertToDatabaseColumn(map);

        // A valid JSON object starts with '{' and ends with '}'
        assertTrue(result.startsWith("{"));
        assertTrue(result.endsWith("}"));
    }

    // ======================================================================
    // convertToEntityAttribute(String) → Map<String, Integer>
    // ======================================================================

    @Test
    void convertToEntityAttribute_should_returnEmptyMap_when_jsonIsNull() {
        Map<String, Integer> result = converter.convertToEntityAttribute(null);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void convertToEntityAttribute_should_returnEmptyMap_when_jsonIsBlank() {
        Map<String, Integer> result = converter.convertToEntityAttribute("   ");

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void convertToEntityAttribute_should_returnEmptyMap_when_jsonIsEmptyString() {
        Map<String, Integer> result = converter.convertToEntityAttribute("");

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void convertToEntityAttribute_should_returnEmptyMap_when_jsonIsEmptyObject() {
        Map<String, Integer> result = converter.convertToEntityAttribute("{}");

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void convertToEntityAttribute_should_deserializeMap_when_jsonHasOneEntry() {
        String json = "{\"FIRE\":2}";

        Map<String, Integer> result = converter.convertToEntityAttribute(json);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(2, result.get("FIRE"));
    }

    @Test
    void convertToEntityAttribute_should_deserializeAllEntries_when_jsonHasMultipleEntries() {
        String json = "{\"WATER\":1,\"COLORLESS\":2}";

        Map<String, Integer> result = converter.convertToEntityAttribute(json);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(1, result.get("WATER"));
        assertEquals(2, result.get("COLORLESS"));
    }

    @Test
    void convertToEntityAttribute_should_throwIllegalArgumentException_when_jsonIsInvalid() {
        String invalidJson = "{not valid json}";

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> converter.convertToEntityAttribute(invalidJson)
        );

        assertTrue(ex.getMessage().contains("Error deserializing energy cost map"));
    }

    // ======================================================================
    // Round-trip: serialize then deserialize preserves data
    // ======================================================================

    @Test
    void roundTrip_should_preserveMapContents() {
        Map<String, Integer> original = new HashMap<>();
        original.put("GRASS", 1);
        original.put("COLORLESS", 2);
        original.put("LIGHTNING", 3);

        String json = converter.convertToDatabaseColumn(original);
        Map<String, Integer> restored = converter.convertToEntityAttribute(json);

        assertEquals(original.size(), restored.size());
        original.forEach((key, value) -> assertEquals(value, restored.get(key)));
    }
}
