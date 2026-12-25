package com.islamyolu.app.muze;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

public class MuseumTextTest {

    private static final List<String> TEXTS = Arrays.asList("sakaliserif", "hirkaiiserif", "kademiserif",
            "sancakiserif", "naliserif", "musafserif", "kisveiserif", "efendimizevi", "kilicveyay");

    @Test
    public void headingsBulletsAndSubtitlesAreSeparated() {
        MuseumText text = MuseumText.parse(" Giriş cümlesi.\n\n ❖Özellikleri:\n1. İslam Öncesi Dönem\n"
                + " • Malzemesi: Siyah ipekten yapılır.\n•Vahyin Toplanması\n\nParagraf cümlesidir. ");
        assertEquals("Giriş cümlesi.", text.intro.get(0).text);
        MuseumText.Section section = text.sections.get(0);
        assertEquals("Özellikleri", section.title);
        assertEquals("İslam Öncesi Dönem", section.lines.get(0).text);
        assertEquals(MuseumText.Kind.SUBTITLE, section.lines.get(0).kind);
        assertEquals(MuseumText.Kind.BULLET, section.lines.get(1).kind);
        assertEquals("Vahyin Toplanması", section.lines.get(2).text);
        assertEquals(MuseumText.Kind.SUBTITLE, section.lines.get(2).kind);
        assertEquals(MuseumText.Kind.PARAGRAPH, section.lines.get(3).kind);
    }

    /** Uygulamadaki bütün eser metinleri: giriş ve bölümler var, işaretler metinde kalmıyor. */
    @Test
    public void everyExhibitTextIsParsed() throws Exception {
        NodeList strings = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File("src/main/res/values/strings.xml")).getElementsByTagName("string");
        int found = 0;
        for (int i = 0; i < strings.getLength(); i++) {
            Element element = (Element) strings.item(i);
            String name = element.getAttribute("name");
            if (!TEXTS.contains(name)) {
                continue;
            }
            found++;
            // Android gibi: satır sonları boşluk sayılır, \n satır sonu olur
            MuseumText text = MuseumText.parse(element.getTextContent()
                    .replaceAll("\\s+", " ").replace("\\n", "\n").replace("\\'", "'"));
            assertFalse(name, text.intro.isEmpty());
            assertTrue(name, text.sections.size() >= 2);
            for (MuseumText.Section section : text.sections) {
                assertFalse(name + ": " + section.title, section.lines.isEmpty());
                for (MuseumText.Line line : section.lines) {
                    assertFalse(line.text, line.text.contains("❖") || line.text.contains("•"));
                }
            }
        }
        assertEquals(TEXTS.size(), found);
    }

    @Test
    public void neighboursWrapAround() {
        MuseumExhibit[] all = MuseumExhibit.values();
        assertEquals(all[all.length - 1], all[0].neighbour(-1));
        assertEquals(all[0], all[all.length - 1].neighbour(1));
        assertEquals(MuseumExhibit.NAL, MuseumExhibit.of("NAL"));
        assertEquals(all[0], MuseumExhibit.of(null));
    }
}
