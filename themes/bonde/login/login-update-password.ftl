<#import "template.ftl" as layout>
<#import "forms.ftl" as forms>
<#import "password-commons.ftl" as passwordCommons>
<#macro passwordField id field label placeholder invalid autofocus=false>
    <div class="${properties.kcFormGroupClass!}">
        <div class="${properties.kcLabelWrapperClass!}">
            <label for="${id}" class="${properties.kcLabelClass!}">${msg(label)} <span class="required">*</span></label>
        </div>
        <div class="${properties.kcInputWrapperClass!}">
            <div class="${properties.kcInputGroup!}" dir="ltr">
                <input type="password" id="${id}" name="${id}" class="${properties.kcInputClass!}"
                       <#if autofocus>autofocus</#if> autocomplete="new-password" aria-describedby="input-help-text-${field}"
                       placeholder="${msg(placeholder)}"
                       aria-invalid="<#if invalid>true</#if>"
                />
                <button class="${properties.kcFormPasswordVisibilityButtonClass!}" type="button" aria-label="${msg('showPassword')}"
                        aria-controls="${id}"  data-password-toggle
                        data-icon-show="${properties.kcFormPasswordVisibilityIconShow!}" data-icon-hide="${properties.kcFormPasswordVisibilityIconHide!}"
                        data-label-show="${msg('showPassword')}" data-label-hide="${msg('hidePassword')}">
                    <i class="${properties.kcFormPasswordVisibilityIconShow!}" aria-hidden="true"></i>
                </button>
            </div>
            <span id="input-help-text-${field}" class="bonde-password-hint">
                <img src="${url.resourcesPath}/img/icon-info.svg" alt="" width="12" height="12"/> ${msg("inputHelpTextPassword")}
            </span>
            <#if messagesPerField.existsError(field)>
                <span id="input-error-${field}" class="${properties.kcInputErrorMessageClass!}" aria-live="polite">
                    ${kcSanitize(messagesPerField.get(field))?no_esc}
                </span>
            </#if>
        </div>
    </div>
</#macro>
<@layout.registrationLayout bodyClass="bonde-screen" displayMessage=!messagesPerField.existsError('password','password-confirm') && !(message?has_content && message.type == 'warning'); section>
    <#if section = "header">
        ${msg("updatePasswordTitle")}
    <#elseif section = "description">
        ${msg("updatePasswordInstruction")}
    <#elseif section = "form">
        <form id="kc-passwd-update-form" class="${properties.kcFormClass!}" onsubmit="login.disabled = true; return true;" action="${url.loginAction}" method="post">
            <@passwordField id="password-new" field="password" label="passwordNew" placeholder="passwordNewPlaceholder"
                            invalid=messagesPerField.existsError('password','password-confirm') autofocus=true />

            <@passwordField id="password-confirm" field="password-confirm" label="passwordConfirm" placeholder="passwordConfirmPlaceholder"
                            invalid=messagesPerField.existsError('password-confirm') />

            <div class="${properties.kcFormGroupClass!}">
                <#-- <@passwordCommons.logoutOtherSessions/> -->

                <div id="kc-form-buttons" class="${properties.kcFormButtonsClass!}">
                    <#if isAppInitiatedAction??>
                        <input name="login" class="${forms.primaryButtonClass(false)}" type="submit" value="${msg("doSubmit")}" />
                        <button class="${properties.kcButtonClass!} ${properties.kcButtonDefaultClass!} ${properties.kcButtonLargeClass!}" type="submit" name="cancel-aia" value="true">${msg("doCancel")}</button>
                    <#else>
                        <input name="login" class="${forms.primaryButtonClass()}" type="submit" value="${msg("loginUpdatePassworddoSubmit")}" />
                    </#if>
                </div>
            </div>
        </form>
        <script type="module" src="${url.resourcesPath}/js/passwordVisibility.js"></script>
    </#if>
</@layout.registrationLayout>