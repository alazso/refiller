# GitHub Secrets Setup Guide

This guide walks you through setting up the required API tokens for automated publishing.

## ⚠️ Security First

**NEVER** commit API tokens to your repository. Always use GitHub Secrets.

## Secret Location Options

You can configure secrets at either level:

### Option 1: Repository-Level Secrets (Recommended for single repo)
**Navigate to:** Repository → Settings → Secrets and variables → Actions → New repository secret

### Option 2: Organization-Level Secrets (Recommended for multiple repos)
**Navigate to:** Organization → Settings → Secrets and variables → Actions → New secret

**Important:** For organization secrets, ensure "Repository access" is configured:
- ✅ Select "Selected repositories" and add this repo, OR
- ✅ Select "Public repositories" (if this repo is public), OR
- ✅ Select "All repositories" (less secure, use with caution)

## Required Secrets

Choose one of the locations above, then add these secrets:

### 1. CurseForge API Key

**Name:** `CURSEFORGE_API_KEY`

**How to get it:**
1. Go to https://authors.curseforge.com/account/api-tokens
2. Click "Generate Token"
3. Copy the token immediately (it's only shown once)
4. Paste into GitHub Secrets

**Note:** You need a CurseForge author account with the Refiller project already created.

---

### 2. Modrinth Token

**Name:** `MODRINTH_TOKEN`

**How to get it:**
1. Go to https://modrinth.com/settings/pats
2. Click "Create a token"
3. Give it a name (e.g., "GitHub Actions")
4. Select scopes: `CREATE_VERSION`, `VERSION_UPLOAD`
5. Click "Create"
6. Copy the token (starts with `mrp_`)
7. Paste into GitHub Secrets

**Note:** You need a Modrinth account with the Refiller project already created.

---

### 3. GitHub Token

**Name:** `GITHUB_TOKEN`

**Status:** ✅ Automatically provided by GitHub Actions

No action needed! GitHub automatically creates this token for each workflow run.

---

### 4. Discord Webhook (Optional)

**Name:** `DISCORD_WEBHOOK`

**How to get it:**
1. Open Discord and go to your server
2. Right-click the channel where you want announcements
3. Select "Edit Channel"
4. Go to "Integrations" → "Webhooks"
5. Click "New Webhook"
6. Give it a name (e.g., "Refiller Releases")
7. Optionally set an avatar
8. Click "Copy Webhook URL"
9. Paste into GitHub Secrets

**Note:** This is optional. If not set, Discord announcements will be skipped.

---

## Verification Checklist

After adding all secrets, verify:

- [ ] `CURSEFORGE_API_KEY` is set
- [ ] `MODRINTH_TOKEN` is set
- [ ] `DISCORD_WEBHOOK` is set (optional)
- [ ] GitHub Actions has write permissions (Settings → Actions → General → Workflow permissions → Read and write permissions)

## Testing the Setup

1. Create a test tag locally:
   ```bash
   git tag v0.1.0-test
   git push origin v0.1.0-test
   ```

2. Monitor the GitHub Actions workflow:
   - Go to Actions tab in your repository
   - Watch the "Release" workflow
   - Check for any errors

3. Verify publications:
   - Check CurseForge project files
   - Check Modrinth project versions
   - Check GitHub Releases
   - Check Discord channel (if configured)

4. Delete the test tag and release:
   ```bash
   git tag -d v0.1.0-test
   git push origin :refs/tags/v0.1.0-test
   ```
   Then manually delete the test release from GitHub, CurseForge, and Modrinth.

## Troubleshooting

### "Invalid API token" Error

- Double-check the token is correctly copied (no extra spaces)
- Ensure the token has the required permissions
- Regenerate the token if it's expired

### "Project not found" Error

- Verify `curseforge_id` and `modrinth_id` in `gradle.properties` are correct
- Ensure your account has access to the project
- Check that the project is published (not draft)

### Workflow Doesn't Trigger

- Ensure the tag follows the pattern `v*` (e.g., `v0.7.0`, `v1.0.0`)
- Check that Actions are enabled for your repository
- Verify workflow file is in `.github/workflows/` directory

### Discord Webhook Not Posting

**Quick Test:** Run the test script locally:
```bash
bash .github/test-discord-webhook.sh "YOUR_WEBHOOK_URL_HERE"
```

Common issues:
- **Organization secret not accessible**: Verify repository access is configured
- **Webhook URL is empty**: The task silently skips if DISCORD_WEBHOOK is not set
- **Webhook was deleted**: Check Discord Server Settings → Integrations → Webhooks
- **Wrong channel permissions**: Ensure the webhook has "Send Messages" permission
- **Webhook URL format**: Should be `https://discord.com/api/webhooks/...`

**How to verify in Actions:**
1. Go to Actions tab → Your workflow run
2. Look for "Check Discord webhook status" step
3. Should say "✅ DISCORD_WEBHOOK is configured"
4. If it says "⚠️ DISCORD_WEBHOOK is not set", the secret isn't accessible

**Manual webhook test:**
```bash
curl -X POST "YOUR_WEBHOOK_URL" \
  -H "Content-Type: application/json" \
  -d '{"username":"Test","content":"Hello from Refiller!"}'
```
If this works but the workflow doesn't, it's a secret access issue.

## Rotating Secrets

If you need to regenerate tokens (recommended periodically for security):

1. Generate new token on the platform
2. Update the GitHub Secret with the new value
3. Trigger a test release to verify it works
4. Revoke the old token on the platform

## Additional Resources

- [GitHub Actions Secrets Docs](https://docs.github.com/en/actions/security-guides/encrypted-secrets)
- [CurseForge API Documentation](https://support.curseforge.com/en/support/solutions/articles/9000197321)
- [Modrinth API Documentation](https://docs.modrinth.com/api-spec/)

