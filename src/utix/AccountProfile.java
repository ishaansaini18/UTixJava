package utix;

abstract class AccountProfile {
    final int id;
    final String name;
    final String email;

    AccountProfile(int id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    abstract String roleTitle();
}
