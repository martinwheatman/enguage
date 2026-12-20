package opt.api.actions.handlers;

import java.util.Map;

import org.enguage.Enguage;
import org.enguage.util.Strings;
import org.enguage.util.Terminator;

import opt.api.actions.ActionHandler;
import opt.api.utils.http.HttpResponse;


public class Interpret extends ActionHandler {

	@Override
    protected HttpResponse post( Map<String, String> head, Map<String, String> body ) {
        String utterance = body.get("utterance");
        String sessionId = body.get("sessionId");

        Strings utteranceStrippedOfTerminator = Terminator.stripTerminator(
            new Strings( utterance.split(" ") ).normalise()
        );

        String reply = Enguage.get().enguage(sessionId, utteranceStrippedOfTerminator);

        return new HttpResponse(reply);
    }
    
}
