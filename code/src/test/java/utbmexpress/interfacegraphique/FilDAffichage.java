package utbmexpress.interfacegraphique;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;

/** Exécute chaque test d'une classe dans le fil d'affichage, comme le jeu : aucune image d'une animation ne passe entre deux vérifications. */
class FilDAffichage implements InvocationInterceptor {
    @Override public void interceptTestMethod(Invocation<Void> test, ReflectiveInvocationContext<Method> contexte, ExtensionContext extension) throws Throwable {
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    test.proceed();
                } catch (Throwable echec) {
                    throw new Echec(echec);
                }
            });
        } catch (InvocationTargetException e) {
            throw e.getCause().getCause();
        }
    }

    private static class Echec extends RuntimeException {
        Echec(Throwable cause) {
            super(cause);
        }
    }
}
