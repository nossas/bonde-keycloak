<#import "template.ftl" as layout>
<#import "forms.ftl" as forms>
<@layout.registrationLayout bodyClass="bonde-screen" displayMessage=false; section>
    <#if section = "header">
        ${msg("bondePasswordUpdatedTitle")}
    <#elseif section = "description">
        ${msg("bondePasswordUpdatedDescription")}
    <#elseif section = "form">
        <form id="bonde-password-updated-form" action="${url.loginAction}" method="post"
              onsubmit="this.querySelector('[type=submit]').disabled = true; return true;">
            <button type="submit"
                    class="${forms.primaryButtonClass()}">${msg("bondeAccessPlatform")}</button>
        </form>
    </#if>
</@layout.registrationLayout>
