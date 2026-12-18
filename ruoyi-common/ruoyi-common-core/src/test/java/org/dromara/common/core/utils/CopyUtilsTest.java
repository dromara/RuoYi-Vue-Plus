package org.dromara.common.core.utils;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class CopyUtilsTest {

    @Test
    void appliesPerCallFieldRenamesAndCustomConverters() {
        Source source = new Source();
        source.setId(12L);
        source.setName("Ada");

        Summary result = CopyUtils.copy(source, Summary.class, mapping -> mapping
            .map("name", "label")
            .map("id", "code", (Long id) -> "#" + id));

        assertEquals("Ada", result.getLabel());
        assertEquals("#12", result.getCode());
    }

    @Test
    void appliesPerCallMappingsToListElements() {
        Source source = new Source();
        source.setId(7L);
        source.setName("Grace");

        List<Summary> results = CopyUtils.copyList(java.util.Set.of(source), Summary.class, mapping -> mapping
            .map("name", "label")
            .map("id", "code", (Long id) -> "#" + id));

        assertEquals("Grace", results.getFirst().getLabel());
        assertEquals("#7", results.getFirst().getCode());
    }

    @Test
    void mapsNestedFieldsAndConvertsValuesWithoutAnnotations() {
        Source source = new Source();
        source.setAddress(new AddressSource(" Main "));
        source.setId(12L);
        CopyUtils.configure(Source.class, Summary.class)
            .map("address.street", "name")
            .map("address.street", "label", String::trim)
            .map("id", "code", (Long id) -> "#" + id)
            .register();
        Summary result = CopyUtils.copy(List.of(source), Summary.class).getFirst();
        assertEquals(" Main ", result.getName());
        assertEquals("Main", result.getLabel());
        assertEquals("#12", result.getCode());
        source.setAddress(null);
        CopyUtils.copy(source, result);
        assertNull(result.getLabel());
        assertNull(result.getName());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
            () -> CopyUtils.configure(Source.class, Summary.class).map("address.missing", "name"));
    }

    @lombok.Data
    public static class Summary {
        private String name;
        private String label;
        private String code;
    }

    @Test
    void copiesMatchingBeanPropertiesWithGeneratedCopier() {
        Source source = new Source();
        source.setId(18L);
        source.setName("Ada");
        source.setEnabled(true);
        source.setAddress(new AddressSource("Street 1"));
        source.setAddresses(List.of(new AddressSource("Street 2"), new AddressSource("Street 3")));
        source.setAddressMap(Map.of("home", new AddressSource("Street 4")));

        Target target = CopyUtils.copy(source, Target.class);

        assertEquals(source.getId(), target.getId());
        assertEquals(source.getName(), target.getName());
        assertEquals(source.isEnabled(), target.isEnabled());
        assertEquals("Street 1", target.getAddress().getStreet());
        assertEquals(List.of("Street 2", "Street 3"), target.getAddresses().stream().map(AddressTarget::getStreet).toList());
        assertEquals("Street 4", target.getAddressMap().get("home").getStreet());
    }

    @Test
    void copiesIntoExistingTargetAndPreservesUnmappedProperties() {
        Source source = new Source();
        source.setId(21L);
        source.setName("Grace");
        Target target = new Target();
        target.setUnmapped("keep");

        assertSame(target, CopyUtils.copy(source, target));
        assertEquals(21L, target.getId());
        assertEquals("Grace", target.getName());
        assertEquals("keep", target.getUnmapped());
    }

    @Test
    void copiesListsAndMapProperties() {
        Source first = new Source();
        first.setId(1L);
        first.setName("first");
        Source second = new Source();
        second.setId(2L);
        second.setName("second");

        List<Target> targets = CopyUtils.copy(List.of(first, second), Target.class);
        Target fromMap = CopyUtils.copy(Map.of(
            "id", 3L,
            "name", "third",
            "address", Map.of("street", "Street 5"),
            "addresses", List.of(Map.of("street", "Street 6"), Map.of("street", "Street 7"))), Target.class);
        ConvertedTarget convertedFromMap = CopyUtils.copy(Map.of("id", "4", "name", 123), ConvertedTarget.class);
        Map<Long, Target> keyed = CopyUtils.copy(List.of(first, second), "id", Target.class);

        assertEquals(List.of(1L, 2L), targets.stream().map(Target::getId).toList());
        assertEquals("third", fromMap.getName());
        assertEquals("Street 5", fromMap.getAddress().getStreet());
        assertEquals(List.of("Street 6", "Street 7"),
            fromMap.getAddresses().stream().map(AddressTarget::getStreet).toList());
        assertEquals(4L, convertedFromMap.getId());
        assertEquals("123", convertedFromMap.getName());
        assertEquals("second", keyed.get(2L).getName());
    }

    @Test
    void followsNullAndEmptyCollectionSemantics() {
        assertNull(CopyUtils.copy((Source) null, Target.class));
        assertNull(CopyUtils.copy((List<Source>) null, Target.class));
        assertEquals(List.of(), CopyUtils.copy(List.of(), Target.class));
    }

    @Test
    void supportsRegisteredFieldNameMappings() {
        AliasSource source = new AliasSource();
        source.setLabel("mapped");
        assertNull(CopyUtils.copy(source, AliasTarget.class).getName());
        assertNull(CopyUtils.copy(source, Target.class).getName());
        CopyUtils.configure(AliasSource.class, AliasTarget.class)
            .map("label", "name")
            .register();

        AliasTarget target = CopyUtils.copy(source, AliasTarget.class);

        assertEquals("mapped", target.getName());
        assertNull(CopyUtils.copy(source, Target.class).getName());
    }

    @Test
    void reusesCopiersAcrossMoreThanFourTargetTypes() {
        Source source = new Source();
        source.setId(42L);
        source.setName("Ada");
        for (int i = 0; i < 3; i++) {
            assertEquals("Ada", CopyUtils.copy(source, Target.class).getName());
            assertEquals("Ada", CopyUtils.copy(source, ParentSource.class).getName());
            assertEquals("Ada", CopyUtils.copy(source, ChildSource.class).getName());
            assertEquals("Ada", CopyUtils.copy(source, AliasTarget.class).getName());
            assertEquals(42L, CopyUtils.copy(source, ConvertedTarget.class).getId());
        }
    }

    @Test
    void cachesMapSettersPerTargetAndIgnoresUnknownKeys() {
        Map<String, Object> row = Map.of("Name", "Ada", "id", "42", "unknown", true);
        Target target = new Target();
        assertSame(target, CopyUtils.copy(row, target));
        assertEquals("Ada", target.getName());
        assertEquals(42L, target.getId());
        assertEquals(42L, CopyUtils.copy(row, ConvertedTarget.class).getId());
        CopyUtils.copy(Map.of("name", "Grace"), target);
        assertEquals("Grace", target.getName());
        assertEquals(42L, target.getId());
    }

    @Test
    void switchesBetweenMapAndBeanRowsAndPreservesKeys() {
        Source bean = new Source();
        bean.setId(1L);
        bean.setName("first");
        ParentSource other = new ParentSource();
        other.setId(1L);
        other.setName("last");
        var rows = java.util.Arrays.asList(bean, null, Map.of("name", "map"), other);
        List<Target> result = CopyUtils.copy(rows, Target.class);
        assertEquals("first", result.getFirst().getName());
        assertNull(result.get(1));
        assertEquals("map", result.get(2).getName());
        assertEquals("last", result.getLast().getName());
        Map<Long, Target> indexed = CopyUtils.copy(java.util.Arrays.asList(bean, null, other), "id", Target.class);
        assertEquals(1, indexed.size());
        assertEquals("last", indexed.get(1L).getName());
        Map<Integer, Object> values = new java.util.LinkedHashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            values.put(i, rows.get(i));
        }
        var copied = CopyUtils.copyMapValues(values, Target.class);
        assertEquals(List.of(0, 1, 2, 3), List.copyOf(copied.keySet()));
        assertNull(copied.get(1));
        assertEquals("map", ((Target) copied.get(2)).getName());
        assertEquals("last", ((Target) copied.get(3)).getName());
    }

    @Test
    void copiesMapRowsThroughListOverload() {
        List<Target> rows = CopyUtils.copy(List.of(Map.of("name", "Ada")), Target.class);
        assertEquals("Ada", rows.getFirst().getName());
    }


    @Test
    void convertsPrimitiveValuesAndSupportsMixedTypesInKeyedMaps() {
        PrimitiveSource primitiveSource = new PrimitiveSource();
        primitiveSource.setCount(42);
        PrimitiveTarget primitiveTarget = CopyUtils.copy(primitiveSource, PrimitiveTarget.class);

        ChildSource child = new ChildSource();
        child.setId(2L);
        child.setName("child");
        ParentSource parent = new ParentSource();
        parent.setId(1L);
        parent.setName("parent");
        Map<Long, Target> keyed = CopyUtils.copy(List.of(parent, child), "id", Target.class);

        assertEquals("42", primitiveTarget.getCount());
        assertEquals(List.of(1L, 2L), keyed.keySet().stream().toList());
        assertEquals("parent", keyed.get(1L).getName());
        assertEquals("child", keyed.get(2L).getName());
    }

    public static class Source {
        private Long id;
        private String name;
        private boolean enabled;
        private AddressSource address;
        private List<AddressSource> addresses;
        private Map<String, AddressSource> addressMap;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public AddressSource getAddress() { return address; }
        public void setAddress(AddressSource address) { this.address = address; }
        public List<AddressSource> getAddresses() { return addresses; }
        public void setAddresses(List<AddressSource> addresses) { this.addresses = addresses; }
        public Map<String, AddressSource> getAddressMap() { return addressMap; }
        public void setAddressMap(Map<String, AddressSource> addressMap) { this.addressMap = addressMap; }
    }

    public static class Target {
        private Long id;
        private String name;
        private boolean enabled;
        private String unmapped;
        private AddressTarget address;
        private List<AddressTarget> addresses;
        private Map<String, AddressTarget> addressMap;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getUnmapped() { return unmapped; }
        public void setUnmapped(String unmapped) { this.unmapped = unmapped; }
        public AddressTarget getAddress() { return address; }
        public void setAddress(AddressTarget address) { this.address = address; }
        public List<AddressTarget> getAddresses() { return addresses; }
        public void setAddresses(List<AddressTarget> addresses) { this.addresses = addresses; }
        public Map<String, AddressTarget> getAddressMap() { return addressMap; }
        public void setAddressMap(Map<String, AddressTarget> addressMap) { this.addressMap = addressMap; }
    }

    public static class AddressSource {
        private String street;

        public AddressSource() { }
        public AddressSource(String street) { this.street = street; }
        public String getStreet() { return street; }
        public void setStreet(String street) { this.street = street; }
    }

    public static class AddressTarget {
        private String street;

        public String getStreet() { return street; }
        public void setStreet(String street) { this.street = street; }
    }

    public static class AliasSource {
        private String label;

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
    }

    public static class AliasTarget {
        private String name;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    public static class ConvertedTarget {
        private long id;
        private String name;

        public long getId() { return id; }
        public void setId(long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    public static class PrimitiveSource {
        private int count;

        public int getCount() { return count; }
        public void setCount(int count) { this.count = count; }
    }

    public static class PrimitiveTarget {
        private String count;

        public String getCount() { return count; }
        public void setCount(String count) { this.count = count; }
    }

    public static class ParentSource {
        private Long id;
        private String name;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    public static class ChildSource extends ParentSource {
    }
}
