package io.github.mcdia1.engender.dialogue;

import java.util.ArrayDeque;
import java.util.Deque;
import javax.annotation.Nullable;

/** Render-frame timing follows MAC 2.5's hotbar overlay. */
public final class DialogueQueue {
    public static final DialogueQueue CLIENT = new DialogueQueue();
    private final Deque<Dialogue> messages = new ArrayDeque<>();
    private String translated;
    private int cursor;
    private int frame;
    private int completedFrames;
    private int alpha;

    public record Frame(Dialogue message, String visibleText, int alpha, boolean showText) {}

    public void add(Dialogue message) {
        if (message.forced()) {
            clear();
        }
        messages.addLast(message);
    }

    public void clear() {
        messages.clear();
        restart();
    }

    private void restart() {
        translated = null;
        cursor = frame = completedFrames = alpha = 0;
    }

    @Nullable
    public Frame renderFrame(boolean paused) {
        Dialogue line = messages.peekFirst();
        if (line == null) {
            return null;
        }
        // Freeze this line while it types out, even if the language changes mid-sentence.
        if (translated == null) translated = line.text().getString();
        String text = translated;
        boolean done = cursor == text.length();
        int opacity = alpha;
        if (!paused) {
            if (!done) {
                alpha = Math.min(150, alpha + 5);
                if (frame % 2 == 0) {
                    cursor = text.offsetByCodePoints(cursor, 1);
                }
            } else if (completedFrames >= 100) {
                alpha = Math.max(0, alpha - 5);
            }
            frame++;
        }
        Frame result = new Frame(line, text.substring(0, cursor), opacity, completedFrames < 100);
        if (!paused && done && ++completedFrames >= 150) {
            messages.removeFirst();
            restart();
        }
        return result;
    }
}
