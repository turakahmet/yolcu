package com.islamyolu.app.ibadet.content;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.util.Collections;
import java.util.List;

/**
 * İbadet bölümünün yazıları (ibadet.json). Aynı dosya uygulamayla birlikte gelir ve GitHub'dan
 * güncellenir; {@link #revision} büyükse yeni içeriktir.
 */
public final class IbadetContent {

    /** Bu uygulamanın okuyabildiği dosya biçimi. */
    static final int SUPPORTED_VERSION = 1;

    int version;
    int revision;
    String arabicSource;
    List<Group> groups;
    List<Topic> topics;

    /** Dosyayı okur ve doğrular; eksik ya da bilinmeyen biçimde {@link JsonParseException} atar. */
    @NonNull
    public static IbadetContent parse(@NonNull String json) {
        IbadetContent content = new Gson().fromJson(json, IbadetContent.class);
        if (content == null || content.version != SUPPORTED_VERSION) {
            throw new JsonParseException("Desteklenmeyen ibadet içeriği sürümü");
        }
        if (content.groups == null || content.groups.isEmpty()
                || content.topics == null || content.topics.isEmpty()) {
            throw new JsonParseException("İbadet içeriği boş");
        }
        for (Group group : content.groups) {
            if (group == null || group.title == null || group.topics == null) {
                throw new JsonParseException("Eksik konu grubu");
            }
        }
        for (Topic topic : content.topics) {
            if (topic == null || topic.id == null || topic.title == null || topic.sections == null) {
                throw new JsonParseException("Eksik konu");
            }
            for (Section section : topic.sections) {
                if (section == null || section.blocks == null || section.blocks.contains(null)) {
                    throw new JsonParseException("Eksik bölüm: " + topic.id);
                }
            }
        }
        return content;
    }

    public int getRevision() {
        return revision;
    }

    /** Kur'an metninin kaynağı; lisansı gereği Arapça ayet gösterilen sayfada yazılır. */
    @Nullable
    public String getArabicSource() {
        return arabicSource;
    }

    @NonNull
    public List<Group> getGroups() {
        return groups;
    }

    @NonNull
    public List<Topic> getTopics() {
        return topics;
    }

    @Nullable
    public Topic findTopic(@Nullable String id) {
        for (Topic topic : topics) {
            if (topic.id.equals(id)) {
                return topic;
            }
        }
        return null;
    }

    /** Listedeki başlık ve altındaki konuların kimlikleri. */
    public static final class Group {
        public String title;
        public List<String> topics;
    }

    public static final class Topic {
        public String id;
        public String title;
        @Nullable
        public String subtitle;
        @Nullable
        public String image;
        public List<Section> sections;

        public Topic() {
        }

        public Topic(@NonNull String title, @Nullable String subtitle, @NonNull List<Section> sections) {
            this.title = title;
            this.subtitle = subtitle;
            this.sections = sections;
        }
    }

    public static final class Section {
        @Nullable
        public String title;
        public List<Block> blocks = Collections.emptyList();

        public Section() {
        }

        public Section(@Nullable String title, @NonNull List<Block> blocks) {
            this.title = title;
            this.blocks = blocks;
        }
    }

    /** Sayfadaki tek parça. Alanların anlamı türe göredir; bilinmeyen tür gösterilmez. */
    public static final class Block {
        public static final String TEXT = "text";
        public static final String HEADING = "heading";
        public static final String ITEM = "item";
        public static final String AYET = "ayet";
        public static final String HADIS = "hadis";
        public static final String ARAPCA = "arapca";
        public static final String DUA = "dua";

        public String type;
        @Nullable
        public String title;
        /** Türkçe metin (ayet, hadis ve duada anlamı) */
        @Nullable
        public String text;
        /** Harekeli Arapça metin */
        @Nullable
        public String ar;
        /** Türkçe okunuş */
        @Nullable
        public String read;
        /** Ayet ya da hadisin kaynağı */
        @Nullable
        public String ref;

        public Block() {
        }

        public Block(@NonNull String type, @Nullable String title, @Nullable String text, @Nullable String ref) {
            this.type = type;
            this.title = title;
            this.text = text;
            this.ref = ref;
        }
    }
}
