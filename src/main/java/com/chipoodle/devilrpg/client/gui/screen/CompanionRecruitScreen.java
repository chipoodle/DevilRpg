package com.chipoodle.devilrpg.client.gui.screen;

import com.chipoodle.devilrpg.guard.GuardIdentity;
import com.chipoodle.devilrpg.guard.companion.CompanionSpecialization;
import com.chipoodle.devilrpg.network.payload.CompanionRecruitConfirmPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

/**
 * Pantalla compacta de reclutamiento de compañero (Fase 2b). Solo presenta datos que el servidor ya
 * validó: nombre, puesto histórico, previsualización determinista de stats y origen. El botón
 * Reclutar envía la elección y el servidor la revalida por completo antes de cualquier claim.
 */
@OnlyIn(Dist.CLIENT)
public class CompanionRecruitScreen extends Screen {
    private final UUID guardUuid;
    private final String guardName;
    private final int role;
    private final int[] stats;
    private final int originX;
    private final int originY;
    private final int originZ;
    private int selectedSpec = CompanionSpecialization.GUERRERO;
    private boolean sent;

    public CompanionRecruitScreen(UUID guardUuid, String guardName, int role, int[] stats,
            int originX, int originY, int originZ) {
        super(Component.literal("Reclutar guardia"));
        this.guardUuid = guardUuid;
        this.guardName = guardName;
        this.role = role;
        this.stats = stats;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
    }

    public boolean matchesGuard(UUID uuid) {
        return guardUuid.equals(uuid);
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int buttonWidth = 62;
        int gap = 4;
        int rowX = centerX - (buttonWidth * 3 + gap * 2) / 2;
        int rowY = centerY + 18;
        addRenderableWidget(Button.builder(Component.literal("Guerrero"),
                b -> selectedSpec = CompanionSpecialization.GUERRERO)
                .bounds(rowX, rowY, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Arquero"),
                b -> selectedSpec = CompanionSpecialization.ARQUERO)
                .bounds(rowX + buttonWidth + gap, rowY, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Mago"),
                b -> selectedSpec = CompanionSpecialization.MAGO)
                .bounds(rowX + (buttonWidth + gap) * 2, rowY, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reclutar"), b -> confirm())
                .bounds(centerX - 46, rowY + 26, 92, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancelar"), b -> this.onClose())
                .bounds(centerX - 46, rowY + 50, 92, 20).build());
    }

    private void confirm() {
        if (sent) {
            return;
        }
        sent = true;
        PacketDistributor.sendToServer(new CompanionRecruitConfirmPayload(guardUuid, selectedSpec));
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int centerY = this.height / 2;
        drawCentered(guiGraphics, "Puesto: " + roleLabel(), centerY - 30);
        drawCentered(guiGraphics, "Fuerza " + stat(0) + " · Destreza " + stat(1)
                + " · Inteligencia " + stat(2), centerY - 16);
        drawCentered(guiGraphics, "Origen: " + originX + ", " + originY + ", " + originZ, centerY - 2);
        drawCentered(guiGraphics, "Especialización: "
                + CompanionSpecialization.displayName(selectedSpec), centerY + 12);
    }

    private void drawCentered(GuiGraphics guiGraphics, String text, int y) {
        guiGraphics.drawCenteredString(this.font, text, this.width / 2, y, 0xFFFFFF);
    }

    private String roleLabel() {
        return role == GuardIdentity.ARQUERO ? "Arquero" : "Espadachín";
    }

    private int stat(int index) {
        return stats != null && index < stats.length ? stats[index] : 0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
