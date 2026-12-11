package utix;

import static utix.ConsoleUI.*;

enum ProposalStatus {
    PENDING(YELLOW),
    APPROVED(GREEN),
    REJECTED(RED);

    final String label;
    private final String displayColor;

    ProposalStatus(String displayColor) {
        this.label = name();
        this.displayColor = displayColor;
    }

    String color() {
        return displayColor;
    }

    static ProposalStatus fromDatabase(String value) {
        try {
            return ProposalStatus.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            return PENDING;
        }
    }
}
