package ar.edu.utn.frc.tup.piii.services.game.attack;

public interface AttackStep {
    void setNext(AttackStep next);
    void execute(AttackContext context);
}
