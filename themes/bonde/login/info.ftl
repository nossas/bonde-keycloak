<#import "template.ftl" as layout>
<#assign goStraightToAction = requiredActions?? && actionUri?has_content && message.summary == msg("confirmExecutionOfActions")>
<@layout.registrationLayout displayMessage=false bodyClass=goStraightToAction?then("bonde-screen", ""); section>
    <#if section = "header">
        <#if goStraightToAction>
            ${msg("bondeRedirecting")}
        <#elseif messageHeader??>
            ${kcSanitize(msg("${messageHeader}"))?no_esc}
        <#else>
            ${message.summary}
        </#if>
    <#elseif section = "form">
    <div id="kc-info-message">
        <#if goStraightToAction>
            <p><a id="bonde-proceed" href="${actionUri}">${msg("proceedWithAction")}</a></p>
            <script>window.location.replace(document.getElementById("bonde-proceed").href);</script>
        <#else>
            <p class="instruction">${message.summary}<#if requiredActions??><#list requiredActions>: <b><#items as reqActionItem>${kcSanitize(msg("requiredAction.${reqActionItem}"))?no_esc}<#sep>, </#items></b></#list><#else></#if></p>
            <#if skipLink??>
            <#else>
                <#if pageRedirectUri?has_content>
                    <p><a href="${pageRedirectUri}">${msg("backToApplication")}</a></p>
                <#elseif actionUri?has_content>
                    <p><a href="${actionUri}">${msg("proceedWithAction")}</a></p>
                <#elseif (client.baseUrl)?has_content>
                    <p><a href="${client.baseUrl}">${msg("backToApplication")}</a></p>
                </#if>
            </#if>
        </#if>
    </div>
    </#if>
</@layout.registrationLayout>
