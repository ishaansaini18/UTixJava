package utix;

class OrganizerAccount extends AccountProfile implements ProposalSubmissionRole {
    OrganizerAccount(int id, String name, String email) {
        super(id, name, email);
    }

    @Override
    String roleTitle() {
        return "organizer";
    }

    @Override
    public boolean canSubmitProposals() {
        return true;
    }
}
