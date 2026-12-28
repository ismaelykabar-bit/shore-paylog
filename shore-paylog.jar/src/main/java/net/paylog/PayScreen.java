package net.paylog;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public class PayScreen extends Screen {
    private int scroll = 0;

    public PayScreen() { super(Text.literal("Payments")); }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        int w = 260, h = 180, x = (width - w) / 2, y = (height - h) / 2;
        c.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF3AA6FF);
        c.fill(x, y, x + w, y + h, 0xF0101418);
        c.drawTextWithShadow(textRenderer, "Your payments (P or Esc to close)", x + 8, y + 8, 0xFFFFFFFF);
        int total = PayLog.ENTRIES.size();
        if (total == 0)
            c.drawTextWithShadow(textRenderer, "No payments recorded yet.", x + 8, y + 28, 0xFFAAAAAA);
        for (int row = 0; row < 12 && scroll + row < total; row++) {
            String[] e = PayLog.ENTRIES.get(total - 1 - scroll - row); // newest first
            boolean in = e[1].equals("IN");
            String line = e[0] + "  " + (in ? e[2] + " paid you " : "You paid " + e[2] + " ") + e[3];
            c.drawTextWithShadow(textRenderer, line, x + 8, y + 26 + row * 12, in ? 0xFF55FF55 : 0xFFFF7777);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int max = Math.max(0, PayLog.ENTRIES.size() - 12);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (PayLog.KEY.matchesKey(input)) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() { return false; }
}
