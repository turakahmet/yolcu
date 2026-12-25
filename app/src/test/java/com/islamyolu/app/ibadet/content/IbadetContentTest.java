package com.islamyolu.app.ibadet.content;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonParseException;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Uygulamayla gelen ibadet.json'un düzeni ve satırlara açılması. */
public class IbadetContentTest {

    private static final Set<String> TYPES = new HashSet<>(Arrays.asList(
            "text", "heading", "item", "ayet", "hadis", "arapca", "dua"));

    private static IbadetContent bundled() throws Exception {
        return IbadetContent.parse(new String(
                Files.readAllBytes(Paths.get("src/main/assets/ibadet/ibadet.json")), StandardCharsets.UTF_8));
    }

    @Test
    public void bundledGroupsPointToExistingTopicsWithImages() throws Exception {
        IbadetContent content = bundled();
        int listed = 0;
        for (IbadetContent.Group group : content.getGroups()) {
            for (String id : group.topics) {
                IbadetContent.Topic topic = content.findTopic(id);
                assertNotNull(id, topic);
                String name = topic.image.substring(topic.image.lastIndexOf('/') + 1);
                assertTrue(name, Files.exists(Paths.get("src/main/assets/ibadet/img", name)));
                listed++;
            }
        }
        assertEquals(content.getTopics().size(), listed);
    }

    @Test
    public void bundledBlocksAreComplete() throws Exception {
        for (IbadetContent.Topic topic : bundled().getTopics()) {
            for (IbadetContent.Section section : topic.sections) {
                for (IbadetContent.Block block : section.blocks) {
                    assertTrue(topic.id + " " + block.type, TYPES.contains(block.type));
                    assertFalse(topic.id, block.text == null || block.text.trim().isEmpty());
                    if (block.type.equals("ayet") || block.type.equals("hadis")) {
                        assertNotNull(block.text, block.ref);
                    }
                    if (block.type.equals("dua") || block.type.equals("arapca")) {
                        assertNotNull(block.text, block.ar);
                        assertNotNull(block.text, block.read);
                    }
                }
            }
        }
    }

    /** Arapça her sözcük harekeli olmalı; harekesiz ya da Arapça dışı metin sızmamalı. */
    @Test
    public void bundledArabicIsVowelled() throws Exception {
        int checked = 0;
        for (IbadetContent.Topic topic : bundled().getTopics()) {
            for (IbadetContent.Section section : topic.sections) {
                for (IbadetContent.Block block : section.blocks) {
                    if (block.ar == null) {
                        continue;
                    }
                    for (String word : block.ar.split(" ")) {
                        assertTrue(word, word.matches("[\\u0600-\\u06FF]+"));
                        if (word.matches(".*[\\u0621-\\u064A].*")) {
                            assertTrue(word, word.matches(".*[\\u064B-\\u0652\\u0670].*"));
                        }
                    }
                    checked++;
                }
            }
        }
        assertTrue(checked > 30);
    }

    @Test
    public void unknownVersionOrBrokenFileIsRejected() {
        assertThrows(JsonParseException.class, () -> IbadetContent.parse(""));
        assertThrows(JsonParseException.class, () -> IbadetContent.parse("{\"version\":2}"));
        assertThrows(JsonParseException.class, () -> IbadetContent.parse("{\"version\":1,\"groups\":[],\"topics\":[]}"));
        assertThrows(JsonParseException.class, () -> IbadetContent.parse(
                "{\"version\":1,\"groups\":[{\"title\":\"a\",\"topics\":[\"x\"]}],\"topics\":[{\"id\":\"x\"}]}"));
        assertThrows(JsonParseException.class, () -> IbadetContent.parse("404: Not Found"));
    }

    @Test
    public void rowsNumberItemsAndCloseCards() {
        IbadetContent.Topic topic = new IbadetContent.Topic("Konu", null, Arrays.asList(
                new IbadetContent.Section("A", Arrays.asList(
                        block("item"), block("item"), block("hadis"), block("bilinmeyen"), block("text"))),
                new IbadetContent.Section("B", Arrays.asList(block("item")))));
        List<TopicRow> rows = TopicRow.of(topic, true);
        StringBuilder kinds = new StringBuilder();
        for (TopicRow row : rows) {
            kinds.append(row.kind).append(row.number).append(row.cardStart ? "[" : "").append(row.cardEnd ? "]" : "").append(' ');
        }
        assertEquals("HEADER0 CHIPS0 TITLE0[ ITEM1 ITEM2] QUOTE0 TEXT0[] TITLE0[ ITEM1] ", kinds.toString());
    }

    @Test
    public void hadithLessonsBecomeItems() {
        List<IbadetContent.Block> blocks = KirkHadis.lessons("1. Birinci ders.\n\n2. İkinci ders.\n\nSon söz.");
        assertEquals(3, blocks.size());
        assertEquals("item", blocks.get(1).type);
        assertEquals("İkinci ders.", blocks.get(1).text);
        assertEquals("text", blocks.get(2).type);
    }

    private static IbadetContent.Block block(String type) {
        return new IbadetContent.Block(type, null, "metin", null);
    }
}
