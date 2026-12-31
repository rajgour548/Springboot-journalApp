
package net.engineeringdigest.journalApp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResetPasswordRequest {

    private String resetToken;
    private String newPassword;

    public String getResetToken() {
        return resetToken;
    }
    public String getNewPassword() {
        return newPassword;
    }

}
