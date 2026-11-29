package umastar.util;

import org.junit.jupiter.api.Test;
import umastar.enums.DocType;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnumSetsTest {

    @Test
    void copyOfHandlesNullEmptyAndNullElements() {
        assertTrue(EnumSets.copyOf(null, DocType.class).isEmpty());
        assertTrue(EnumSets.copyOf(Set.of(), DocType.class).isEmpty());

        Set<DocType> copied = EnumSets.copyOf(
                Arrays.asList(DocType.IMPORT_PERMIT, null, DocType.HEALTH_CERT, DocType.IMPORT_PERMIT),
                DocType.class);

        assertEquals(EnumSet.of(DocType.HEALTH_CERT, DocType.IMPORT_PERMIT), copied);
    }
}

