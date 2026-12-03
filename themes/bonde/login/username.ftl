<#macro restartLogin>
<div id="kc-username" class="${properties.kcFormGroupClass!}">
    <label id="kc-attempted-username">
        <span>${msg("showUsername")}</span> <strong>${auth.attemptedUsername}</strong>
    </label>
    <a id="reset-login" href="${url.loginRestartFlowUrl}">
        ${msg("restartLogin")}
        <i class="fa fa-refresh" aria-hidden="true"></i>
    </a>
</div>
</#macro>