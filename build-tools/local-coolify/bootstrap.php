<?php

try {
    require '/var/www/html/vendor/autoload.php';
    $app = require '/var/www/html/bootstrap/app.php';
    $app->make(Illuminate\Contracts\Console\Kernel::class)->bootstrap();

    if (env('APP_NAME') !== 'Coolify4j Local Lab' || env('DB_HOST') !== 'postgres') {
        fwrite(STDERR, "Refusing to bootstrap an unrecognized local lab.\n");
        exit(1);
    }

    $user = App\Models\User::find(0);
    if ($user === null) {
        fwrite(STDERR, "The local root user is not initialized yet.\n");
        exit(1);
    }

    $settings = App\Models\InstanceSettings::findOrFail(0);
    $settings->is_api_enabled = true;
    $settings->is_auto_update_enabled = false;
    $settings->is_registration_enabled = false;
    $settings->save();

    $team = App\Models\Team::findOrFail(0);
    $team->show_boarding = false;
    $team->save();

    $project = App\Models\Project::firstOrCreate(['team_id' => 0, 'name' => 'coolify4j-validation']);
    $environment = $project->environments()->firstOrCreate(['name' => 'validation']);

    $clientPath = '/lab/state/client.env';
    if (! file_exists($clientPath)) {
        $issued = $user->createToken('coolify4j-local-validation',
            ['read', 'write', 'deploy', 'delete', 'read:sensitive'], null, 0);
        $content = 'COOLIFY_URL=https://localhost:18443' . "\n"
            . 'COOLIFY_API_TOKEN=' . $issued->plainTextToken . "\n"
            . 'COOLIFY_PROJECT_UUID=' . $project->uuid . "\n"
            . 'COOLIFY_ENVIRONMENT_UUID=' . $environment->uuid . "\n";
        if (file_put_contents($clientPath, $content, LOCK_EX) === false) {
            fwrite(STDERR, "Could not write the local client configuration.\n");
            exit(1);
        }
        chmod($clientPath, 0600);
    }

    echo "Local API enabled; isolated project/environment and dedicated client configuration are ready.\n";
} catch (Throwable $exception) {
    fwrite(STDERR, "Local bootstrap failed; inspect the local container privately.\n");
    exit(1);
}
