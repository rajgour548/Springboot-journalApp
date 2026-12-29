
package net.engineeringdigest.journalApp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PendingSignup {

    private String userName;
    private String actualName;
    private String email;
    private String passwordHash;
    private boolean sentimentAnalysis=true;
}
