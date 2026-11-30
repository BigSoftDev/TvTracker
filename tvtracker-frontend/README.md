# TvTrackerFrontend

This project was generated with [Angular CLI](https://github.com/angular/angular-cli) version 18.0.4.

## Development server

Run `npm start` to start the Angular development server on all network
interfaces and proxy `/api` requests to the backend at `http://localhost:8080`.
On the laptop, navigate to `http://localhost:4200/`.

To access the app from a phone on the same private Wi-Fi network:

1. Start the backend and database on the laptop.
2. Start the frontend with `npm start`.
3. Allow inbound TCP port `4200` through Windows Defender Firewall for the
   **Private** profile and local subnet only.
4. On the phone, open `http://<laptop-private-IP>:4200/` (for example,
   `http://192.168.1.25:4200/`).

Create the firewall rule from an elevated PowerShell window:

```powershell
New-NetFirewallRule -DisplayName "TvTracker Angular Dev Server (Private LAN)" `
  -Direction Inbound -Action Allow -Protocol TCP -LocalPort 4200 `
  -Profile Private -RemoteAddress LocalSubnet
```

The Angular dev server forwards API calls through the laptop, so the phone does
not need direct access to backend port `8080` or database port `5432`. Keep this
development setup on a trusted LAN; it is not intended for public hosting.

## Code scaffolding

Run `ng generate component component-name` to generate a new component. You can also use `ng generate directive|pipe|service|class|guard|interface|enum|module`.

## Build

Run `ng build` to build the project. The build artifacts will be stored in the `dist/` directory.

## Running unit tests

Run `ng test` to execute the unit tests via [Karma](https://karma-runner.github.io).

## Running end-to-end tests

Run `ng e2e` to execute the end-to-end tests via a platform of your choice. To use this command, you need to first add a package that implements end-to-end testing capabilities.

## Further help

To get more help on the Angular CLI use `ng help` or go check out the [Angular CLI Overview and Command Reference](https://angular.dev/tools/cli) page.
