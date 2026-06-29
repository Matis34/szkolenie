package devices.configuration.installation;

class FinalizationBlockedException extends RuntimeException {

    final InstallationProcess.Prerequisites prerequisites;

    FinalizationBlockedException(InstallationProcess.Prerequisites prerequisites) {
        super("Cannot finalize: prerequisites not met");
        this.prerequisites = prerequisites;
    }
}
