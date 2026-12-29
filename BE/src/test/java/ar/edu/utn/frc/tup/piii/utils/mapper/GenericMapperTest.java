package ar.edu.utn.frc.tup.piii.utils.mapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.modelmapper.ModelMapper;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link GenericMapper}.
 * ModelMapper is mocked to isolate GenericMapper's own branching logic.
 */
@ExtendWith(MockitoExtension.class)
class GenericMapperTest {

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private GenericMapper genericMapper;

    // ======================================================================
    // map(source, targetClass)
    // ======================================================================

    @Test
    void map_should_returnNull_when_sourceIsNull() {
        String result = genericMapper.map(null, String.class);

        assertNull(result);
        // ModelMapper must NOT be called when source is null
        verify(modelMapper, never()).map(any(), any(Class.class));
    }

    @Test
    void map_should_delegateToModelMapper_when_sourceIsNotNull() {
        Source source = new Source("hello");
        Target expected = new Target("hello");

        when(modelMapper.map(source, Target.class)).thenReturn(expected);

        Target result = genericMapper.map(source, Target.class);

        assertNotNull(result);
        assertEquals("hello", result.value);
        verify(modelMapper).map(source, Target.class);
    }

    @Test
    void map_should_returnWhateverModelMapperReturns_when_sourceIsNotNull() {
        Source source = new Source("data");
        when(modelMapper.map(source, Target.class)).thenReturn(null);

        Target result = genericMapper.map(source, Target.class);

        assertNull(result);
        verify(modelMapper).map(source, Target.class);
    }

    // ======================================================================
    // mapList(sourceList, targetClass)
    // ======================================================================

    @Test
    void mapList_should_returnEmptyList_when_sourceListIsNull() {
        List<Target> result = genericMapper.mapList(null, Target.class);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(modelMapper, never()).map(any(), any(Class.class));
    }

    @Test
    void mapList_should_returnEmptyList_when_sourceListIsEmpty() {
        List<Target> result = genericMapper.mapList(Collections.emptyList(), Target.class);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(modelMapper, never()).map(any(), any(Class.class));
    }

    @Test
    void mapList_should_mapEachElement_when_sourceListHasElements() {
        Source s1 = new Source("a");
        Source s2 = new Source("b");
        Target t1 = new Target("a");
        Target t2 = new Target("b");

        when(modelMapper.map(s1, Target.class)).thenReturn(t1);
        when(modelMapper.map(s2, Target.class)).thenReturn(t2);

        List<Target> result = genericMapper.mapList(List.of(s1, s2), Target.class);

        assertEquals(2, result.size());
        assertEquals("a", result.get(0).value);
        assertEquals("b", result.get(1).value);
        verify(modelMapper).map(s1, Target.class);
        verify(modelMapper).map(s2, Target.class);
    }

    @Test
    void mapList_should_preserveOrder_when_mappingMultipleElements() {
        List<Source> sources = List.of(new Source("first"), new Source("second"), new Source("third"));

        when(modelMapper.map(any(Source.class), eq(Target.class)))
                .thenAnswer(invocation -> {
                    Source src = invocation.getArgument(0);
                    return new Target(src.value);
                });

        List<Target> result = genericMapper.mapList(sources, Target.class);

        assertEquals(3, result.size());
        assertEquals("first",  result.get(0).value);
        assertEquals("second", result.get(1).value);
        assertEquals("third",  result.get(2).value);
    }

    // ======================================================================
    // Simple inner types used as mapping fixtures
    // ======================================================================

    private static class Source {
        final String value;
        Source(String value) { this.value = value; }
    }

    private static class Target {
        final String value;
        Target(String value) { this.value = value; }
    }
}
