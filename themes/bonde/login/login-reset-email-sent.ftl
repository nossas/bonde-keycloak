<#import "template.ftl" as layout>
<#import "forms.ftl" as forms>
<@layout.registrationLayout bodyClass="bonde-screen" displayMessage=false; section>
    <#if section = "header">
        ${msg("bondeResetSentTitle")}
    <#elseif section = "description">
        <#if bondeSentTo?has_content>
            ${msg("bondeResetSentTo")} <strong>${bondeSentTo}</strong>.
        <#else>
            ${msg("bondeResetSentGeneric")}
        </#if>
    <#elseif section = "form">
        <div id="bonde-reset-sent">
            <p class="bonde-reset-help">
                <strong>${msg("bondeNotReceived")}</strong>
                ${msg("bondeNotReceivedHelp")}
            </p>

            <form id="bonde-resend-form" action="${url.loginAction}" method="post">
                <input type="hidden" name="resend" value="true"/>
                <button type="submit" id="bonde-resend"
                        class="${forms.primaryButtonClass()}"
                        data-wait="${bondeResendWait?c}"
                        data-label="${msg("bondeResend")}"
                        data-waiting-label="${msg("bondeResendIn")}"
                        <#if (bondeResendWait > 0)>disabled</#if>>${msg("bondeResend")}</button>
            </form>

            <div class="bonde-reset-links">
                <a class="bonde-back-link" href="${url.loginUrl}">
                    <svg width="16" height="16" viewBox="0 0 16 16" fill="none" stroke="currentColor"
                         stroke-width="1.25" stroke-linecap="round" stroke-linejoin="round"
                         aria-hidden="true" focusable="false">
                        <path d="M14 8H2M6.5 3.5 2 8l4.5 4.5"/>
                    </svg>
                    ${msg("bondeBackToLogin")}
                </a>
                <a href="${url.loginRestartFlowUrl}">${msg("bondeUseAnotherEmail")}</a>
            </div>
        </div>
        <script src="${url.resourcesPath}/js/reset-email-sent.js"></script>
    </#if>
</@layout.registrationLayout>
