package com.islamyolu.app.home;

import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.islamyolu.app.Service.BadgeService;
import com.islamyolu.app.game.GenericGameActivity;
import com.islamyolu.app.game.InfoGameActivity;
import com.islamyolu.app.game.MatchesGameActivity;
import com.islamyolu.app.game.WordGameActivity;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;

/** Oyunu açar; katılım yalnızca burada, oyun açılırken sayılır. */
final class ContestLauncher {

    private ContestLauncher() {
    }

    static void start(@NonNull Context context, @NonNull ContestGame game) {
        Class<?> screen = game == ContestGame.WORD ? WordGameActivity.class
                : game == ContestGame.MATCHES ? MatchesGameActivity.class : InfoGameActivity.class;
        open(context, game, new Intent(context, screen));
    }

    /** @param level 0: normal, 1: zor */
    static void startCategory(@NonNull Context context, @NonNull ContestGame game, int seconds, int level) {
        if (game.category == null) {
            throw new IllegalArgumentException(game + " konu yarışması değil");
        }
        open(context, game, new Intent(context, GenericGameActivity.class)
                .putExtra("gameType", game.category.name())
                .putExtra("sure", seconds)
                .putExtra("seviye", level));
    }

    private static void open(Context context, ContestGame game, Intent intent) {
        SoundManager.from(context).play(AppSound.PLAY_GAME);
        int joins = AppPreferences.from(context).game().incrementJoinCount(game.countKey);
        if (joins >= ContestGame.BADGE_JOINS && game.badge != null) {
            new BadgeService(context).enableBadge(game.badge);
        }
        context.startActivity(intent);
    }
}
