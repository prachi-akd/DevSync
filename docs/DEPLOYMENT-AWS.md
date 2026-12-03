# Deploying SecureAPI on AWS (EC2 + RDS)

This guide places the React console and scanner behind Nginx on one EC2 instance, with MySQL on
Amazon RDS. The lab target runs on the same instance bound to localhost so it is not reachable from
the internet.

## 1. Resources

1. **VPC** with a public subnet (EC2) and private subnet (RDS), or a single VPC with RDS publicly
   inaccessible and security-group locked to the EC2 SG.
2. **EC2** — Amazon Linux 2023 or Ubuntu 22.04+, t3.small or larger, security group:
   - inbound 80/443 from the world (or your IP)
   - inbound 22 from your IP only
   - no inbound 8080/8081
3. **RDS MySQL 8** — create two databases (or one with two schemas): `secureapi_scanner`,
   `secureapi_target`. Security group: inbound 3306 **only** from the EC2 security group.
4. Optional: Elastic IP + Route 53 A record for `secureapi.example.org`.

## 2. Software on the instance

```bash
# Amazon Linux 2023 example
sudo dnf install -y java-21-amazon-corretto-devel nginx git
# Node 20 via NodeSource or nvm — required to build the frontend
curl -fsSL https://rpm.nodesource.com/setup_20.x | sudo bash -
sudo dnf install -y nodejs
```

Clone this repository to e.g. `/home/ec2-user/authlens`.

## 3. Install

```bash
cd /home/ec2-user/authlens
sudo deploy/install.sh
```

The script builds both JARs and the frontend, installs them under `/opt/secureapi` and
`/var/www/secureapi`, copies systemd units, and creates `/etc/secureapi/*.env` from the examples if
missing.

## 4. Configure secrets

Edit as root (`chmod 600`):

- [`deploy/env/scanner.env.example`](../deploy/env/scanner.env.example) → `/etc/secureapi/scanner.env`
- [`deploy/env/target.env.example`](../deploy/env/target.env.example) → `/etc/secureapi/target.env`

Set distinct `SCANNER_JWT_SECRET`, `SCANNER_ENCRYPTION_KEY`, `TARGET_JWT_SECRET`, and strong RDS
passwords. Generate with `openssl rand -base64 48`.

Point both `DB_URL`s at RDS. Keep `SCANNER_ALLOW_PRIVATE_NETWORKS=true` so the scanner can reach the
local target (`127.0.0.1:8081`).

## 5. Nginx and TLS

`deploy/install.sh` installs [`deploy/nginx/secureapi.conf`](../deploy/nginx/secureapi.conf). Set
`server_name`, then:

```bash
sudo certbot --nginx -d secureapi.example.org
sudo nginx -t && sudo systemctl reload nginx
```

Only `/api/` is proxied to the scanner. The target stays on `127.0.0.1:8081`.

## 6. Start services

```bash
sudo systemctl enable --now secureapi-target secureapi-scanner
curl -s http://127.0.0.1:8080/api/health
curl -s http://127.0.0.1:8081/v3/api-docs | head
```

Log in via HTTPS, create a target with base URL `http://127.0.0.1:8081`, import the OpenAPI spec,
add lab accounts, and run a comparative scan.

## 7. Hardening checklist

- [ ] Vulnerable lab scenarios never exposed on a public port
- [ ] RDS not publicly accessible
- [ ] Env files mode 600, owned by root
- [ ] Remove `SCANNER_ADMIN_PASSWORD` from the env after first boot
- [ ] Rotate JWT / encryption keys with a planned re-onboarding of target credentials
- [ ] Nginx access logs must **not** include `$http_authorization`
- [ ] Security groups: 8080/8081 closed from the internet
- [ ] Regular `dnf`/`apt` updates and unattended security patches

## 8. Updates

```bash
cd /home/ec2-user/authlens && git pull
sudo deploy/install.sh
sudo systemctl restart secureapi-target secureapi-scanner
sudo systemctl reload nginx
```
