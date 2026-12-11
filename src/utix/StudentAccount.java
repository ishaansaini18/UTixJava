package utix;

class StudentAccount extends AccountProfile implements TicketBookingRole {
    StudentAccount(int id, String name, String email) {
        super(id, name, email);
    }

    @Override
    String roleTitle() {
        return "student";
    }

    @Override
    public boolean canBookTickets() {
        return true;
    }
}
