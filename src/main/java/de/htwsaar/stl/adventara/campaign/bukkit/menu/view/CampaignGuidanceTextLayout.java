package de.htwsaar.stl.adventara.campaign.bukkit.menu.view;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.apache.commons.text.WordUtils;

/** Wraps platform-free guidance text into ordered lines suitable for a paginated menu. */
public final class CampaignGuidanceTextLayout {

    /** Creates a stateless guidance text layout. */
    public CampaignGuidanceTextLayout() {
    }

    /**
     * Wraps every guidance step without dropping long names or objective detail.
     *
     * @param guidance complete immutable guidance presentation
     * @param lineWidth maximum wrapped line width; must be positive
     * @return every status or step line in order, with the highlighted step marked first
     * @throws NullPointerException if {@code guidance} is {@code null}
     * @throws IllegalArgumentException if {@code lineWidth} is not positive
     */
    public List<String> wrap(CampaignGuidancePresentation guidance, int lineWidth) {
        Objects.requireNonNull(guidance, "guidance");
        if (lineWidth <= 0) {
            throw new IllegalArgumentException("lineWidth must be greater than zero");
        }

        if (guidance.orderedSteps().isEmpty()) {
            return wrapParagraphs(List.of(guidance.statusText()), "", lineWidth);
        }

        List<String> lines = new ArrayList<>();
        for (int stepIndex = 0; stepIndex < guidance.orderedSteps().size(); stepIndex++) {
            String marker = stepIndex == 0 ? "★ " : "• ";
            String[] paragraphs = guidance.orderedSteps().get(stepIndex).split("\\R", -1);
            for (int paragraphIndex = 0; paragraphIndex < paragraphs.length; paragraphIndex++) {
                String prefix = paragraphIndex == 0 ? marker : "  ";
                lines.addAll(wrapParagraphs(
                        List.of(paragraphs[paragraphIndex]), prefix, lineWidth
                ));
            }
        }
        return List.copyOf(lines);
    }

    /** Wraps one or more paragraphs while breaking long unspaced names when necessary. */
    private List<String> wrapParagraphs(List<String> paragraphs, String prefix, int lineWidth) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : paragraphs) {
            String wrapped = WordUtils.wrap(prefix + paragraph, lineWidth, "\n", true);
            lines.addAll(List.of(wrapped.split("\\R", -1)));
        }
        return List.copyOf(lines);
    }
}
